package dev.primitivesurvival.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Keep the last swing, not a duration calculated with a weapon that may have changed. */
public final class MeleeCadence {
    private long lastSwing = Long.MIN_VALUE;

    public static int interval(Mob mob) {
        double speed = mob.getAttributeValue(Attributes.ATTACK_SPEED);
        return speed > 0 ? Math.max(1, Mth.ceil((float)(20.0 / speed))) : Integer.MAX_VALUE;
    }

    int remaining(Mob mob) {
        if (mob.getAttributeValue(Attributes.ATTACK_SPEED) <= 0) return Integer.MAX_VALUE;
        if (lastSwing == Long.MIN_VALUE) return 0;
        return (int)Math.max(0, interval(mob) - (mob.level().getGameTime() - lastSwing));
    }

    void swung(Mob mob) {
        lastSwing = mob.level().getGameTime();
    }
}
