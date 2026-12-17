package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EraPortalMixin {
    @Inject(method="canUsePortal",at=@At("HEAD"),cancellable=true)
    private void primitive$portal(boolean ignorePassenger,CallbackInfoReturnable<Boolean> cir){
        var level=((Entity)(Object)this).level();
        if(level.dimension()==Level.OVERWORLD && PrimitiveDifficulty.realistic(level))cir.setReturnValue(false);
    }
}
