package dev.primitivesurvival.client.mixin;

import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mute automated game runs without writing options.txt or changing Windows audio. */
@Mixin(Options.class)
public abstract class TestAudioMixin {
    @Inject(method = "getFinalSoundSourceVolume", at = @At("HEAD"), cancellable = true)
    private void primitive$testVolume(SoundSource source, CallbackInfoReturnable<Float> result) {
        if (Boolean.getBoolean("primitive.muteGameAudio")) result.setReturnValue(0.0F);
    }
}
