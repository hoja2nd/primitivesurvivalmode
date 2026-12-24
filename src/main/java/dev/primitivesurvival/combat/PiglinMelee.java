package dev.primitivesurvival.combat;

import java.util.Set;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.behavior.OneShot;

/** One instance per fight activity. Vanilla keeps its targeting, visibility and ranged checks. */
public final class PiglinMelee extends OneShot<Mob> {
    private final MeleeCadence cadence = new MeleeCadence();
    // A zero-duration memory clears on the next brain tick. Cadence owns the actual delay.
    private final OneShot<Mob> strike = MeleeAttack.create(0);

    @Override public Set<MemoryModuleType<?>> getRequiredMemories() { return strike.getRequiredMemories(); }

    @Override public boolean trigger(ServerLevel level, Mob mob, long time) {
        if (cadence.remaining(mob) != 0 || !strike.trigger(level, mob, time)) return false;
        cadence.swung(mob);
        return true;
    }
}
