package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.DimensionStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class BuildingReplacementMixin {
    @Inject(method="setBlockState",at=@At("RETURN"))
    private void primitive$forget(BlockPos pos,BlockState state,int flags,CallbackInfoReturnable<BlockState> ci) {
        var chunk=(LevelChunk)(Object)this;
        if(ci.getReturnValue()!=null && ci.getReturnValue().getBlock()!=state.getBlock()
            && chunk.getLevel().dimension()==Level.NETHER && !chunk.getLevel().isClientSide())
            DimensionStructures.forget(chunk,pos);
    }
}
