package dev.primitivesurvival.mixin;

import dev.primitivesurvival.world.Foliage;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WalkNodeEvaluator.class)
public abstract class LeavesPathMixin {
    @Inject(method="getPathTypeFromState",at=@At("HEAD"),cancellable=true)
    private static void primitive$open(BlockGetter level,BlockPos pos,CallbackInfoReturnable<PathType> cir){
        var state=level.getBlockState(pos);
        if(Foliage.leaves(state))cir.setReturnValue(state.getFluidState().is(FluidTags.WATER)?PathType.WATER:PathType.OPEN);
    }
}
