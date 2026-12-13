package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.test.HerbalRevisionClientTest;
import net.minecraft.client.sounds.*;
import net.minecraft.client.resources.sounds.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Observe sound requests while the test-only native volume override keeps the game silent. */
@Mixin(SoundManager.class)
public abstract class DrinkSoundProbeMixin {
    @Inject(method="play",at=@At("HEAD"))
    private void primitive$drink(SoundInstance sound,CallbackInfoReturnable<SoundEngine.PlayResult> ci){if(sound.getIdentifier().toString().equals("minecraft:entity.generic.drink"))HerbalRevisionClientTest.DRINK_SOUNDS.incrementAndGet();if(sound.getIdentifier().toString().equals("minecraft:block.honey_block.place"))dev.primitivesurvival.test.ShieldControlsClientTest.HONEY_SOUNDS.incrementAndGet();dev.primitivesurvival.test.Panning2713ClientTest.capture(sound);dev.primitivesurvival.test.Trough2821ClientCases.sound(sound);dev.primitivesurvival.test.Equine2821ClientCases.sound(sound);dev.primitivesurvival.test.Cigar2822ClientTest.sound(sound);dev.primitivesurvival.test.Footsteps2823ClientTest.sound(sound);dev.primitivesurvival.test.Revision2839ClientTest.sound(sound);if(sound.getIdentifier().toString().equals("minecraft:entity.sheep.shear"))dev.primitivesurvival.test.Hive2822ClientCases.shearSounds++;if(sound.getIdentifier().toString().equals("minecraft:block.honey_block.break"))dev.primitivesurvival.test.Honey2822ClientCases.honeySounds++;}
}
