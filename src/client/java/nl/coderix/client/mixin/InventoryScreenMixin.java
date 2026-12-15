package nl.coderix.client.mixin;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import nl.coderix.IMorphedPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(InventoryScreen.class)
public class InventoryScreenMixin {

    /**
     * In 26.4 the paper-doll rendering moved from InventoryScreen's own
     * extractEntityInInventoryFollowsMouse to the static
     * EntityPortraitWidget.extractEntityInInventoryFollowsMouse called by
     * extractBackground, and it builds the render state directly from the
     * renderer, bypassing EntityRenderDispatcher#extractEntity. Swap the
     * player for its morph at the call site.
     */
    private static final org.slf4j.Logger LOGGER =
            org.slf4j.LoggerFactory.getLogger("IdentityLite-InventoryMixin");

    @ModifyArg(
            method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/social/EntityPortraitWidget;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V"),
            index = 7)
    private static Entity identityLite$renderMorphInInventory(Entity entity) {
        if (entity instanceof IMorphedPlayer morphedPlayer) {
            LivingEntity morph = morphedPlayer.getMorphEntity();
            LOGGER.info("paper-doll: entity={} morph={}", entity.getClass().getSimpleName(),
                    morph == null ? "null" : morph.getClass().getSimpleName());
            if (morph != null) {
                return morph;
            }
        }
        return entity;
    }
}
