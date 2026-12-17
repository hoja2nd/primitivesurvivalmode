package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.furnace.NetherHeat;
import net.minecraft.core.particles.*;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FurnaceBlock.class)
public abstract class FurnaceFlameMixin {
    @ModifyExpressionValue(method="animateTick",at=@At(value="FIELD",target="Lnet/minecraft/core/particles/ParticleTypes;FLAME:Lnet/minecraft/core/particles/SimpleParticleType;"))
    private SimpleParticleType primitive$flame(SimpleParticleType original,BlockState state) {
        return state.getValue(NetherHeat.SOUL) ? ParticleTypes.SOUL_FIRE_FLAME : original;
    }
}
