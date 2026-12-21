package nl.coderix.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.WalkAnimationState;
import nl.coderix.IMorphedPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {

    @Inject(method = "extractEntity", at = @At("HEAD"), cancellable = true)
    private void identityLite$extractMorphState(Entity entity, float f, CallbackInfoReturnable<EntityRenderState> cir) {
        if (entity instanceof IMorphedPlayer morphedPlayer) {
            LivingEntity morph = morphedPlayer.getMorphEntity();
            if (morph != null) {
                // Sync properties for rendering
                morph.tickCount = entity.tickCount;
                morph.setPos(entity.getX(), entity.getY(), entity.getZ());
                morph.xo = entity.xo;
                morph.yo = entity.yo;
                morph.zo = entity.zo;
                morph.xOld = entity.xOld;
                morph.yOld = entity.yOld;
                morph.zOld = entity.zOld;
                morph.setYRot(entity.getYRot());
                morph.yRotO = entity.yRotO;
                morph.setXRot(entity.getXRot());
                morph.xRotO = entity.xRotO;
                
                if (entity instanceof LivingEntity livingEntity) {
                    morph.yBodyRot = livingEntity.yBodyRot;
                    morph.yBodyRotO = livingEntity.yBodyRotO;
                    morph.yHeadRot = livingEntity.yHeadRot;
                    morph.yHeadRotO = livingEntity.yHeadRotO;
                }

                // Extract and return the morph state instead of the player state
                EntityRenderDispatcher dispatcher = (EntityRenderDispatcher) (Object) this;
                LivingEntitySwingAccessor morphSwing = (LivingEntitySwingAccessor) morph;
                LivingEntity.SwingState originalSwing = morphSwing.identityLite$getSwingState();
                WalkAnimationState originalWalk = morphSwing.identityLite$getWalkAnimation();
                EntityRenderState state;
                try {
                    // 26.3 stores the hand, swing type and interpolated progress together.
                    // Borrow the player's state only while extracting this frame.
                    if (entity instanceof LivingEntity livingEntity) {
                        morphSwing.identityLite$setSwingState(
                                ((LivingEntitySwingAccessor) livingEntity).identityLite$getSwingState());
                        // The morph entity never ticks, so its walk phase stays at zero;
                        // drive it from the player's phase so limbs animate while walking.
                        WalkAnimationState walk = morphSwing.identityLite$getWalkAnimation();
                        WalkAnimationState playerWalk =
                                ((LivingEntitySwingAccessor) livingEntity).identityLite$getWalkAnimation();
                        if (walk != playerWalk) {
                            morphSwing.identityLite$setWalkAnimation(new WalkAnimationState());
                            walk = morphSwing.identityLite$getWalkAnimation();
                        }
                        walk.update(f, 0.4F, morph.isBaby() ? 3.0F : 1.0F);
                    }
                    state = dispatcher.extractEntity(morph, f);
                } finally {
                    morphSwing.identityLite$setSwingState(originalSwing);
                    morphSwing.identityLite$setWalkAnimation(originalWalk);
                }
                cir.setReturnValue(state);
            }
        }
    }
}
