package dev.primitivesurvival.combat;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class WeaponMeleeGoal extends MeleeAttackGoal {
    private final MeleeCadence cadence = new MeleeCadence();

    public WeaponMeleeGoal(PathfinderMob mob, double speed) {
        super(mob, speed, true);
    }

    public int attackIntervalTicks() { return MeleeCadence.interval(mob); }
    @Override protected int getAttackInterval() { return attackIntervalTicks(); }
    @Override protected void resetAttackCooldown() { cadence.swung(mob); }
    @Override protected boolean isTimeToAttack() { return cadence.remaining(mob) == 0; }
    @Override protected int getTicksUntilNextAttack() { return cadence.remaining(mob); }
}
