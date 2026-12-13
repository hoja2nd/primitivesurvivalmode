package dev.primitivesurvival.mixin;

import dev.primitivesurvival.world.Foliage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class LeavesStepMixin {
    @Shadow public float moveDist;
    @Shadow private float nextStep;
    @Shadow protected abstract float nextStep();
    // Replace the native footstep at its native cadence; never layer a second sound on grass.
    @Inject(method="walkingStepSound",at=@At("HEAD"),cancellable=true)
    private void primitive$rustle(BlockPos pos,BlockState ground,CallbackInfo ci){
        var entity=(Entity)(Object)this;
        if(Foliage.touching(entity)){
            var sound=SoundType.GRASS;
            entity.playSound(sound.getStepSound(),sound.getVolume()*.15F,sound.getPitch());ci.cancel();
        }
    }
    @Inject(method="applyMovementEmissionAndPlaySound",at=@At("TAIL"))
    private void primitive$airRustle(Entity.MovementEmission emission,Vec3 movement,BlockPos pos,BlockState state,CallbackInfo ci){
        var entity=(Entity)(Object)this;
        if(emission.emitsSounds()&&moveDist>nextStep&&entity.level().getBlockState(entity.getOnPos()).isAir()&&Foliage.touching(entity)){
            var sound=SoundType.GRASS;
            entity.playSound(sound.getStepSound(),sound.getVolume()*.15F,sound.getPitch());nextStep=nextStep();
        }
    }
}
