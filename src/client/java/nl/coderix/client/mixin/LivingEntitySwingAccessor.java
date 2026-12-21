package nl.coderix.client.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntitySwingAccessor {
    @Accessor("swingState")
    LivingEntity.SwingState identityLite$getSwingState();

    @Mutable
    @Accessor("swingState")
    void identityLite$setSwingState(LivingEntity.SwingState state);

    @Accessor("walkAnimation")
    WalkAnimationState identityLite$getWalkAnimation();

    @Mutable
    @Accessor("walkAnimation")
    void identityLite$setWalkAnimation(WalkAnimationState walkAnimation);
}
