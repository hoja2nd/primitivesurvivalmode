package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.primitivesurvival.tribes.CampClearings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VineBlock.class)
public abstract class CampVineGrowthMixin {
    @Inject(method="randomTick",at=@At("HEAD"),cancellable=true)
    private void primitive$clearIndoorVine(BlockState state,ServerLevel level,BlockPos pos,RandomSource random,CallbackInfo callback){
        if(CampClearings.indoors(level,pos)){
            level.removeBlock(pos,false);
            callback.cancel();
        }
    }

    @WrapOperation(method="randomTick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean primitive$stopIndoorSpread(ServerLevel level,BlockPos pos,BlockState state,int flags,Operation<Boolean> original){
        return !CampClearings.indoors(level,pos)&&original.call(level,pos,state,flags);
    }
}
