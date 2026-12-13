package dev.primitivesurvival.mixin;

import dev.primitivesurvival.tribes.CampClearings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class CampVineWorldgenMixin {
    @Inject(method="setBlock",at=@At("HEAD"),cancellable=true)
    private void primitive$keepVinesOutside(BlockPos pos,BlockState state,int flags,int limit,CallbackInfoReturnable<Boolean> result){
        if(state.is(Blocks.VINE)&&CampClearings.indoors((WorldGenRegion)(Object)this,pos))result.setReturnValue(false);
    }
}
