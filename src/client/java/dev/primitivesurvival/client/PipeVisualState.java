package dev.primitivesurvival.client;
import net.minecraft.world.entity.HumanoidArm;
public interface PipeVisualState {
    boolean primitive$pipe(HumanoidArm arm);
    float primitive$inhale(HumanoidArm arm);
    void primitive$pipe(HumanoidArm arm,boolean held,float progress);
}
