package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.world.TreeFire;
import dev.primitivesurvival.world.SurfaceCoverBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(FireBlock.class)
public abstract class NetherFireMixin {
    // Apply state-dependent protection to the final odds, including Fabric registrations.
    @ModifyExpressionValue(method="checkBurnOut",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/block/FireBlock;getBurnOdds(Lnet/minecraft/world/level/block/state/BlockState;)I"))
    private int primitive$protectWetWood(int odds,Level world,BlockPos pos) {
        if(odds==0)return 0;
        var state=world.getBlockState(pos);
        return TreeFire.wetTrough(state) || SurfaceCoverBlock.burning(state) ? 0 : odds;
    }

    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void primitive$douseOnWater(BlockState state,ServerLevel world,BlockPos pos,
            net.minecraft.util.RandomSource random,CallbackInfo ci) {
        if(TreeFire.wetTrough(world.getBlockState(pos.below()))){
            world.removeBlock(pos,false);
            ci.cancel();
            return;
        }
        for(var entry:FireBlock.PROPERTY_BY_DIRECTION.entrySet()){
            if(state.getValue(entry.getValue()) && TreeFire.wetTrough(world.getBlockState(pos.relative(entry.getKey())))){
                world.removeBlock(pos,false);
                ci.cancel();
                return;
            }
        }
    }

    @ModifyExpressionValue(method="tick",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/core/HolderSet;)Z"))
    private boolean primitive$netherOnly(boolean original,BlockState state,ServerLevel world,BlockPos pos) {
        return world.getBlockState(pos.below()).is(Blocks.NETHERRACK) ? world.dimension()==Level.NETHER : original;
    }
}
