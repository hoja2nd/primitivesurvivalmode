package dev.primitivesurvival.mixin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.core.BlockPos;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.BaseFireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Disable fire's portal-only placement/activation path, retaining ordinary fire and existing portals. */
@Mixin(BaseFireBlock.class)
public abstract class NoNetherPortalIgnitionMixin {
    @ModifyExpressionValue(method="getState",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/SoulFireBlock;canSurviveOnBlock(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean primitive$ordinaryFire(boolean soul,BlockGetter level,BlockPos pos){
        return soul && (!(level instanceof LevelAccessor world)||!dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world));
    }
    @Inject(method="inPortalDimension",at=@At("HEAD"),cancellable=true)
    private static void primitive$noIgnitionPortal(Level level,CallbackInfoReturnable<Boolean> ci){ci.setReturnValue(false);}
}
