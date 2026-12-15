package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FireBlock.class)
public abstract class NetherFireMixin {
    @ModifyExpressionValue(method="tick",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/core/HolderSet;)Z"))
    private boolean primitive$netherOnly(boolean original,BlockState state,ServerLevel world,BlockPos pos) {
        return world.getBlockState(pos.below()).is(Blocks.NETHERRACK) ? world.dimension()==Level.NETHER : original;
    }
}
