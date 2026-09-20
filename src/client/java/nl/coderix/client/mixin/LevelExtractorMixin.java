package nl.coderix.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
    @Redirect(method = "extractPlayerState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"),
            require = 1)
    private EntityRenderState identityLite$extractLocalAvatar(LevelExtractor extractor, Entity entity, float partialTick) {
        // The first-person player state requires AvatarRenderState in 26.3.
        // Bypass morph substitution only here; world rendering still uses the mob.
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        return dispatcher.getRenderer(entity).createRenderState(entity, partialTick);
    }
}
