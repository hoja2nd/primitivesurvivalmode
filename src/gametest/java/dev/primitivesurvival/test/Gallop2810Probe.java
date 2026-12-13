package dev.primitivesurvival.test;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
/** Common test-only state; the dedicated test server never resolves client interfaces. */
public final class Gallop2810Probe {
    public static volatile AbstractHorse monitored;
    public static volatile int pathSearches;
}
