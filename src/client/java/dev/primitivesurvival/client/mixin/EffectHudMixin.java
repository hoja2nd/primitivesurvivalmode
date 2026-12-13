package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.EffectHud;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class EffectHudMixin {
    @Shadow @Final private Minecraft minecraft;
    @Inject(method="extractEffects",at=@At("HEAD"),cancellable=true)
    private void primitive$compactEffects(GuiGraphicsExtractor graphics,DeltaTracker delta,CallbackInfo ci){EffectHud.render(minecraft,graphics);ci.cancel();}
}
