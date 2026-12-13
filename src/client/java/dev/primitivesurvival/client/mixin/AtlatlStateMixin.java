package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.*;
@Mixin(AvatarRenderState.class)
public abstract class AtlatlStateMixin implements AtlatlVisualState {
    @Unique private AtlatlMotion.Pose primitive$rightAtlatl=AtlatlMotion.Pose.NONE,primitive$leftAtlatl=AtlatlMotion.Pose.NONE;
    @Unique private int primitive$torchArms;
    public AtlatlMotion.Pose primitive$atlatlPose(HumanoidArm arm){return arm==HumanoidArm.RIGHT?primitive$rightAtlatl:primitive$leftAtlatl;}
    public void primitive$atlatlPose(HumanoidArm arm,AtlatlMotion.Pose pose){if(arm==HumanoidArm.RIGHT)primitive$rightAtlatl=pose;else primitive$leftAtlatl=pose;}
    public boolean primitive$torchGrip(HumanoidArm arm){return (primitive$torchArms&(arm==HumanoidArm.RIGHT?1:2))!=0;}
    public void primitive$torchGrip(HumanoidArm arm,boolean held){int bit=arm==HumanoidArm.RIGHT?1:2;primitive$torchArms=held?primitive$torchArms|bit:primitive$torchArms&~bit;}
}
