package dev.primitivesurvival.mounts;
public interface MountAccess {
    MountState primitive$mount();
    void primitive$mountVisual(int phase,boolean reins);
    int primitive$mountPhase();
    boolean primitive$hasReins();
    net.minecraft.world.SimpleContainer primitive$cargo();
}
