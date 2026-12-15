package nl.coderix.client.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import nl.coderix.IMorphedPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * CreativeModeInventoryScreen overrides extractBackground and draws the
 * paper-doll through its own EntityPortraitWidget call site, so the plain
 * InventoryScreenMixin does not cover creative mode. Swap the player for its
 * morph here as well.
 */
@Mixin(CreativeModeInventoryScreen.class)
public class CreativeInventoryScreenMixin {

    @ModifyArg(
            method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/social/EntityPortraitWidget;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V"),
            index = 7)
    private static Entity identityLite$renderMorphInCreativeInventory(Entity entity) {
        if (entity instanceof IMorphedPlayer morphedPlayer) {
            LivingEntity morph = morphedPlayer.getMorphEntity();
            if (morph != null) {
                return morph;
            }
        }
        return entity;
    }
}
