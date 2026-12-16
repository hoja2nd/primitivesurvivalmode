package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EndPodiumFeature.class)
public abstract class EndPodiumMixin {
    // The return podium is built in the live End, outside the chunk-generation filter.
    @WrapWithCondition(method="place",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;setBlock(Lnet/minecraft/world/level/LevelWriter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private boolean primitive$noTorch(EndPodiumFeature feature,LevelWriter level,BlockPos pos,BlockState state) {
        return !(state.getBlock() instanceof BaseTorchBlock);
    }
}
