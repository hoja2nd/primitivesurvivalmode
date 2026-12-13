package dev.primitivesurvival.tribes;

import java.util.UUID;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** A UUID is selected at spawn and saved by vanilla, so a person's voice never rerolls. */
public enum PaleVoice {
    VINDICATOR(SoundEvents.VINDICATOR_AMBIENT,SoundEvents.VINDICATOR_HURT,SoundEvents.VINDICATOR_DEATH),
    PILLAGER(SoundEvents.PILLAGER_AMBIENT,SoundEvents.PILLAGER_HURT,SoundEvents.PILLAGER_DEATH),
    EVOKER(SoundEvents.EVOKER_AMBIENT,SoundEvents.EVOKER_HURT,SoundEvents.EVOKER_DEATH),
    ILLUSIONER(SoundEvents.ILLUSIONER_AMBIENT,SoundEvents.ILLUSIONER_HURT,SoundEvents.ILLUSIONER_DEATH);

    public final SoundEvent ambient,hurt,death;
    PaleVoice(SoundEvent ambient,SoundEvent hurt,SoundEvent death){this.ambient=ambient;this.hurt=hurt;this.death=death;}
    public static PaleVoice forId(UUID id){return values()[Math.floorMod(Long.hashCode(id.getMostSignificantBits()^Long.rotateLeft(id.getLeastSignificantBits(),17)),4)];}
}
