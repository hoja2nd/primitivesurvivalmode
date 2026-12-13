package dev.primitivesurvival.mixin;

import dev.primitivesurvival.world.Foliage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class LeavesStateMixin {
    private boolean primitive$leaves(){return Foliage.leaves((BlockState)(Object)this);}
    @Inject(method={"getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"},at=@At("HEAD"),cancellable=true)
    private void primitive$collision(CallbackInfoReturnable<VoxelShape> cir){if(primitive$leaves())cir.setReturnValue(Shapes.empty());}
    @Inject(method={"isSuffocating","isViewBlocking","isCollisionShapeFullBlock"},at=@At("HEAD"),cancellable=true)
    private void primitive$notSolid(CallbackInfoReturnable<Boolean> cir){if(primitive$leaves())cir.setReturnValue(false);}
    @Inject(method="isPathfindable",at=@At("HEAD"),cancellable=true)
    private void primitive$path(CallbackInfoReturnable<Boolean> cir){if(primitive$leaves())cir.setReturnValue(true);}
}
