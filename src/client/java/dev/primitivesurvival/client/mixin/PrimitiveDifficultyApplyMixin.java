package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(WorldOptionsScreen.class)
public abstract class PrimitiveDifficultyApplyMixin {
    @Inject(method="hasChanges",at=@At("RETURN"),cancellable=true)
    private void primitive$pending(CallbackInfoReturnable<Boolean> cir){if(PrimitiveDifficultyClient.changed((WorldOptionsScreen)(Object)this))cir.setReturnValue(true);}
    // Queue the profile before vanilla's lock packet when both are applied together.
    @Inject(method="applyChanges",at=@At("HEAD"))
    private void primitive$apply(CallbackInfo ci){PrimitiveDifficultyClient.apply((WorldOptionsScreen)(Object)this);}
}
