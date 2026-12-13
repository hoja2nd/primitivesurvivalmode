package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.DimensionStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class DimensionWritesMixin {
    @ModifyVariable(method="setBlock",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private BlockState primitive$period(BlockState state){return DimensionStructures.prepare(state);}
    @Inject(method="setBlock",at=@At("RETURN"))
    private void primitive$record(BlockPos pos,BlockState state,int flags,int limit,CallbackInfoReturnable<Boolean> ci){
        if(ci.getReturnValue())DimensionStructures.record((WorldGenRegion)(Object)this,pos,state);
    }
}
