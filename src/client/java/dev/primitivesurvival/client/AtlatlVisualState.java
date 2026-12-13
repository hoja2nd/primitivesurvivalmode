package dev.primitivesurvival.client;
import net.minecraft.world.entity.HumanoidArm;
public interface AtlatlVisualState {
    AtlatlMotion.Pose primitive$atlatlPose(HumanoidArm arm);
    void primitive$atlatlPose(HumanoidArm arm,AtlatlMotion.Pose pose);
    boolean primitive$torchGrip(HumanoidArm arm);
    void primitive$torchGrip(HumanoidArm arm,boolean held);
}
