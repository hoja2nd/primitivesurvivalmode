package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.tobacco.Tobacco;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Keep the normal vehicle sprint checks, while smoking on foot remains sprint-restricted. */
@Mixin(LocalPlayer.class)
public abstract class SmokingMountedSprintMixin {
    @Inject(method="isSlowDueToUsingItem",at=@At("RETURN"),cancellable=true)
    private void riddenSmoke(CallbackInfoReturnable<Boolean> ci){var p=(LocalPlayer)(Object)this;if(p.isPassenger()&&Tobacco.inhaling(p))ci.setReturnValue(false);}
}
