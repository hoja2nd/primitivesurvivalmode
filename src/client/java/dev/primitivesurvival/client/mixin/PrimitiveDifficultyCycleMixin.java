package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(CycleButton.class)
public abstract class PrimitiveDifficultyCycleMixin {
    @Inject(method="cycleValue",at=@At("HEAD"),cancellable=true)
    private void primitive$cycle(int step,CallbackInfo ci){if(PrimitiveDifficultyClient.cycle((CycleButton<?>)(Object)this,step))ci.cancel();}
    @Inject(method="createLabelForValue",at=@At("HEAD"),cancellable=true)
    private void primitive$label(Object value,CallbackInfoReturnable<Component> cir){var button=(CycleButton<?>)(Object)this;if(PrimitiveDifficultyClient.bound(button))cir.setReturnValue(PrimitiveDifficultyClient.label(button));}
    @Inject(method="createFullName",at=@At("HEAD"),cancellable=true)
    private void primitive$narration(Object value,CallbackInfoReturnable<MutableComponent> cir){var button=(CycleButton<?>)(Object)this;if(PrimitiveDifficultyClient.bound(button))cir.setReturnValue(PrimitiveDifficultyClient.label(button));}
    @Inject(method="updateTooltip",at=@At("TAIL"))
    private void primitive$tooltip(CallbackInfo ci){PrimitiveDifficultyClient.tooltip((CycleButton<?>)(Object)this);}
}
