package nl.coderix.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import nl.coderix.IMorphedPlayer;
import nl.coderix.network.MorphSyncPayload;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class MorphCommand {
    private static volatile List<Identifier> livingEntityTypeIds;

    // MC 26.4: CommandBox.convertNodePermissionCheck rejects raw lambdas in
    // requires(); only PermissionProviderCheck (or fabric's PermissionPredicates) is accepted.
    private static final PermissionProviderCheck<CommandSourceStack> REQUIRES_GAMEMASTER =
            new PermissionProviderCheck<>(new PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));

    // MC 26.4: suggests() rejects raw lambdas; suggestions must be a CustomSuggestion
    // (fabric validates via CustomSuggestion.castOrThrow). CustomSuggestion is sealed,
    // ServerOnlyCustomSuggestion fits dynamic server-side suggestions.
    private static final ServerOnlyCustomSuggestion LIVING_ENTITY_TYPE_SUGGESTIONS = new ServerOnlyCustomSuggestion() {
        @Override
        public java.util.concurrent.CompletableFuture<Suggestions> generate(
                MinecraftServer server,
                CommandContext<? extends SuggestionContext> context,
                SuggestionsBuilder builder) {
            for (Identifier id : getLivingEntityTypeIds(context.getSource().level())) {
                builder.suggest(id.toString());
            }
            return builder.buildFuture();
        }
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess) {
        dispatcher.register(Commands.literal("morph")
                .requires(REQUIRES_GAMEMASTER)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("type", IdentifierArgument.id())
                                .suggests(LIVING_ENTITY_TYPE_SUGGESTIONS.toBrigadier())
                                .executes(context -> morph(
                                        context.getSource(),
                                        EntityArgument.getPlayers(context, "targets"),
                                        IdentifierArgument.getId(context, "type"),
                                        false
                                ))
                                .then(Commands.argument("baby", BooleanArgument.bool())
                                        .executes(context -> morph(
                                                context.getSource(),
                                                EntityArgument.getPlayers(context, "targets"),
                                                IdentifierArgument.getId(context, "type"),
                                                BooleanArgument.getBool(context, "baby")
                                        )))))
        );

        dispatcher.register(Commands.literal("unmorph")
                .requires(REQUIRES_GAMEMASTER)
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(context -> {
                            CommandSourceStack source = context.getSource();
                            Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");

                            for (ServerPlayer player : targets) {
                                IMorphedPlayer morphedPlayer = (IMorphedPlayer) player;
                                morphedPlayer.setMorph(null);
                                syncMorph(player);
                            }

                            source.sendSuccess(() -> Component.translatable(
                                    "command.identity_lite.unmorph.success", targets.size()
                            ), true);
                            return targets.size();
                        }))
        );
    }

    private static int morph(CommandSourceStack source, Collection<ServerPlayer> targets, Identifier id, boolean baby) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null || !isLivingEntityType(source.getLevel(), type)) {
            source.sendFailure(Component.translatable("command.identity_lite.morph.unknown_type", id.toString()));
            return 0;
        }

        boolean actualBaby = false;
        boolean firstTarget = true;
        for (ServerPlayer player : targets) {
            IMorphedPlayer morphedPlayer = (IMorphedPlayer) player;
            morphedPlayer.setMorph(type, baby);
            syncMorph(player);
            if (firstTarget) {
                actualBaby = morphedPlayer.isBabyMorph();
                firstTarget = false;
            }
        }

        String morphId = EntityType.getKey(type).toString();
        String successKey = actualBaby ? "command.identity_lite.morph.success.baby" : "command.identity_lite.morph.success";
        source.sendSuccess(() -> Component.translatable(
                successKey, targets.size(), morphId
        ), true);
        return targets.size();
    }

    public static boolean isLivingEntityType(Level level, EntityType<?> type) {
        Entity entity;
        try {
            entity = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        } catch (RuntimeException exception) {
            return false;
        }

        boolean living = entity instanceof LivingEntity;
        if (entity != null) {
            entity.discard();
        }
        return living;
    }

    private static List<Identifier> getLivingEntityTypeIds(Level level) {
        List<Identifier> cachedIds = livingEntityTypeIds;
        if (cachedIds != null) {
            return cachedIds;
        }

        synchronized (MorphCommand.class) {
            if (livingEntityTypeIds == null) {
                List<Identifier> ids = new ArrayList<>();
                for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                    if (isLivingEntityType(level, type)) {
                        ids.add(EntityType.getKey(type));
                    }
                }
                livingEntityTypeIds = List.copyOf(ids);
            }
            return livingEntityTypeIds;
        }
    }

    private static void syncMorph(ServerPlayer player) {
        IMorphedPlayer morphedPlayer = (IMorphedPlayer) player;
        EntityType<?> type = morphedPlayer.getMorph();
        String morphId = type == null ? "" : EntityType.getKey(type).toString();
        MorphSyncPayload payload = new MorphSyncPayload(
                player.getUUID(),
                morphId,
                type != null && morphedPlayer.isBabyMorph()
        );

        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer tracker : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(tracker, payload);
        }
    }
}
