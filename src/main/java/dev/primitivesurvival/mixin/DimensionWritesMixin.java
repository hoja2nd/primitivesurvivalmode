package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.DimensionStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class DimensionWritesMixin {
    @ModifyVariable(method="setBlock",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private BlockState primitive$period(BlockState state){return DimensionStructures.prepare(state);}
    // Huge fungi can replace fire while decorating a neighbouring chunk after the gates are built.
    @Inject(method="setBlock",at=@At("HEAD"),cancellable=true)
    private void primitive$braziers(BlockPos pos,BlockState state,int flags,int limit,CallbackInfoReturnable<Boolean> ci){
        if (!state.is(Blocks.NETHER_WART_BLOCK) && !state.is(Blocks.WARPED_WART_BLOCK)
                && !state.is(Blocks.SHROOMLIGHT) && !state.is(Blocks.CRIMSON_STEM) && !state.is(Blocks.WARPED_STEM)) return;
        var region=(WorldGenRegion)(Object)this;
        if (region.getLevel().dimension()!=net.minecraft.world.level.Level.NETHER) return;
        var chunk=region.getChunk(pos.getX()>>4,pos.getZ()>>4,net.minecraft.world.level.chunk.status.ChunkStatus.EMPTY,false);
        if (chunk!=null && DimensionStructures.owned(chunk,pos)
                && chunk.getBlockState(pos).is(Blocks.SOUL_FIRE)) ci.setReturnValue(false);
    }
    @Inject(method="setBlock",at=@At("RETURN"))
    private void primitive$record(BlockPos pos,BlockState state,int flags,int limit,CallbackInfoReturnable<Boolean> ci){
        if(ci.getReturnValue())DimensionStructures.record((WorldGenRegion)(Object)this,pos,state);
    }
}
