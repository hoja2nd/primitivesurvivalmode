package dev.primitivesurvival.mixin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Disable fire's portal-only placement/activation path, retaining ordinary fire and existing portals. */
@Mixin(BaseFireBlock.class)
public abstract class NoNetherPortalIgnitionMixin {
    @Inject(method="inPortalDimension",at=@At("HEAD"),cancellable=true)
    private static void primitive$noIgnitionPortal(Level level,CallbackInfoReturnable<Boolean> ci){ci.setReturnValue(false);}
}
