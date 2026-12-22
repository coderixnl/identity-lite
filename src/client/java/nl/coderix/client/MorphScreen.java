package nl.coderix.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import nl.coderix.network.MorphRequestPayload;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class MorphScreen extends Screen {
    private final List<MorphOption> allMorphs = new ArrayList<>();
    private final List<MorphOption> availableMorphs = new ArrayList<>();
    private int scrollOffset = 0;
    // Adult shows every living type; Baby shows only babyable types.
    // Default is Adult so the menu opens on the full list.
    private boolean babyMode = false;
    private Checkbox variantToggle;
    private static final int ICONS_PER_ROW = 6;
    private static final int ICON_SIZE = 40;
    private static final int PADDING = 10;

    public MorphScreen() {
        super(Component.translatable("screen.identity_lite.morph"));
    }

    private static final org.slf4j.Logger LOGGER =
            org.slf4j.LoggerFactory.getLogger("IdentityLite-MorphScreen");

    @Override
    protected void init() {
        super.init();
        LOGGER.info("init(): level={}, existing={}", minecraft.level, allMorphs.size());
        if (minecraft.level != null && allMorphs.isEmpty()) {
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                try {
                    // 26.4: create(level, reason) returns null when canSpawn() fails
                    // (feature flags, peaceful-only mobs). ignoreChecks bypasses that.
                    net.minecraft.world.entity.EntitySpawnRequest request =
                            new net.minecraft.world.entity.EntitySpawnRequest(net.minecraft.world.entity.EntitySpawnReason.COMMAND, true);
                    net.minecraft.world.entity.Entity entity = type.create(minecraft.level, request);
                    if (entity instanceof LivingEntity living) {
                        living.setId(1000000 + allMorphs.size());
                        allMorphs.add(new MorphOption(type, living, false));

                        net.minecraft.world.entity.Entity babyEntity = type.create(minecraft.level, request);
                        if (babyEntity instanceof Mob babyMob) {
                            babyMob.setBaby(true);
                            if (babyMob.isBaby()) {
                                babyMob.setId(1000000 + allMorphs.size());
                                allMorphs.add(new MorphOption(type, babyMob, true));
                            }
                        }
                    }
                } catch (Exception e) {
                    LOGGER.warn("Failed to create morph for {}: {}", BuiltInRegistries.ENTITY_TYPE.getKey(type), e.toString());
                }
            }
            LOGGER.info("init(): collected {} morph options", allMorphs.size());
        }
        refreshOptions();

        // Horizontal group centered on screen: reset button + variant
        // checkbox side by side. Checkbox label shows the mode to switch
        // TO; unchecked = Adult (default) mode.
        int groupWidth = 200 + 10 + 90;
        int groupX = width / 2 - groupWidth / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("button.identity_lite.unmorph"), button -> {
            ClientPlayNetworking.send(new MorphRequestPayload("", false));
            this.minecraft.setScreenAndShow(null);
        }).bounds(groupX, 10, 200, 20).build());

        this.variantToggle = Checkbox.builder(
                        Component.translatable("button.identity_lite.babies"), this.font)
                .pos(groupX + 210, 10)
                .selected(false)
                .onValueChange((checkbox, value) -> setBabyMode(value))
                .build();
        this.addRenderableWidget(this.variantToggle);
    }

    private void setBabyMode(boolean baby) {
        if (this.babyMode == baby) return;
        this.babyMode = baby;
        refreshOptions();
        this.scrollOffset = 0;
        // Label shows the mode you would switch to next.
        if (this.variantToggle != null) {
            this.variantToggle.setMessage(Component.translatable(baby ? "button.identity_lite.adults" : "button.identity_lite.babies"));
        }
    }

    /** Rebuilds the visible option list for the active mode. */
    private void refreshOptions() {
        availableMorphs.clear();
        for (MorphOption option : allMorphs) {
            if (option.baby() == babyMode) {
                availableMorphs.add(option);
            }
        }
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        final int mouseX = context.mouseX();
        final int mouseY = context.mouseY();

        if (availableMorphs.isEmpty()) return;

        int startX = (width - (ICONS_PER_ROW * (ICON_SIZE + PADDING))) / 2;
        int startY = 40;

        int visibleRows = (height - 60) / (ICON_SIZE + PADDING);

        for (int i = 0; i < availableMorphs.size(); i++) {
            int row = i / ICONS_PER_ROW - scrollOffset;
            int col = i % ICONS_PER_ROW;

            if (row < 0 || row >= visibleRows) continue;

            int x = startX + col * (ICON_SIZE + PADDING);
            int y = startY + row * (ICON_SIZE + PADDING);

            // Draw box
            context.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, 0x80000000);

            MorphOption option = availableMorphs.get(i);
            try {
                // Build the render state ourselves (same as the private
                // EntityPortraitWidget.extractRenderState) so we can fit each entity:
                // vanilla uses a fixed 30f scale (px per block) tuned for its 49x70 paper-doll
                // slot; our cells are 40x40 and mobs vary wildly in size.
                EntityRenderState state = buildRenderState(option.displayEntity());
                float extent = Math.max(Math.max(state.boundingBoxWidth, state.boundingBoxHeight), 0.5F);
                float scale = Math.min(Math.max((ICON_SIZE - 8) / extent, 5.0F), 30.0F);

                // The PiP render state captures the current scissor rect, so clipping here
                // guarantees big entities (dragon, golem) never spill into neighbouring cells.
                context.enableScissor(x, y, x + ICON_SIZE, y + ICON_SIZE);
                net.minecraft.client.gui.screens.social.EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                        context, x, y, x + ICON_SIZE, y + ICON_SIZE, scale, 0.0625F, 0.025F, state
                );
                context.disableScissor();
            } catch (Exception e) {
                context.centeredText(this.font, Component.literal(BuiltInRegistries.ENTITY_TYPE.getKey(option.type()).getPath()), x + ICON_SIZE / 2, y + ICON_SIZE / 2 - 4, 0xFFFFFF);
            }

            if (mouseX >= x && mouseX <= x + ICON_SIZE && mouseY >= y && mouseY <= y + ICON_SIZE) {
                context.outline(x, y, ICON_SIZE, ICON_SIZE, 0xFFFFFF);
            }
        }
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.@NonNull MouseButtonEvent event, boolean isSecondary) {
        if (super.mouseClicked(event, isSecondary)) return true;

        if (availableMorphs.isEmpty()) return false;

        double mouseX = event.x();
        double mouseY = event.y();

        int startX = (width - (ICONS_PER_ROW * (ICON_SIZE + PADDING))) / 2;
        int startY = 40;
        int visibleRows = (height - 60) / (ICON_SIZE + PADDING);

        for (int i = 0; i < availableMorphs.size(); i++) {
            int row = i / ICONS_PER_ROW - scrollOffset;
            int col = i % ICONS_PER_ROW;

            if (row < 0 || row >= visibleRows) continue;

            int x = startX + col * (ICON_SIZE + PADDING);
            int y = startY + row * (ICON_SIZE + PADDING);

            if (mouseX >= x && mouseX <= x + ICON_SIZE && mouseY >= y && mouseY <= y + ICON_SIZE) {
                MorphOption option = availableMorphs.get(i);
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(option.type()).toString();
                ClientPlayNetworking.send(new MorphRequestPayload(id, option.baby()));
                this.minecraft.setScreenAndShow(null);
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maxOffset = Math.max(0, (availableMorphs.size() + ICONS_PER_ROW - 1) / ICONS_PER_ROW - (height - 60) / (ICON_SIZE + PADDING));
        scrollOffset -= (int) Math.signum(verticalAmount);
        if (scrollOffset < 0) scrollOffset = 0;
        if (scrollOffset > maxOffset) scrollOffset = maxOffset;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Mirrors the private EntityPortraitWidget.extractRenderState in 26.4. */
    private EntityRenderState buildRenderState(net.minecraft.world.entity.Entity entity) {
        EntityRenderer<? super net.minecraft.world.entity.Entity, ?> renderer =
                minecraft.getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.eyeHeight /= living.scale;
            living.scale = 1.0F;
        }
        return state;
    }

    private record MorphOption(EntityType<?> type, LivingEntity displayEntity, boolean baby) {
    }
}
