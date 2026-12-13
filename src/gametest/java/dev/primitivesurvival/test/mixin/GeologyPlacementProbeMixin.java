package dev.primitivesurvival.test.mixin;

import dev.primitivesurvival.test.GeologyPlacementAudit;
import dev.primitivesurvival.world.Geology;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Geology.GeologyFeature.class)
public abstract class GeologyPlacementProbeMixin {
    @Redirect(method={"place","placePockets"},at=@At(value="INVOKE",target="Lnet/minecraft/world/level/chunk/ChunkAccess;setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;"),require=5,allow=5)
    private BlockState primitive$audit(ChunkAccess chunk,BlockPos pos,BlockState target,int flags){
        if(!GeologyPlacementAudit.ENABLED)return chunk.setBlockState(pos,target,flags);
        var before=chunk.getBlockState(pos);var result=chunk.setBlockState(pos,target,flags);
        GeologyPlacementAudit.check(before,chunk.getBlockState(pos));return result;
    }
}
