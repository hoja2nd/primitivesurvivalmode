package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.PipeVisualState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.*;
@Mixin(AvatarRenderState.class)
public abstract class PipeStateMixin implements PipeVisualState {
    @Unique private int primitive$pipeArms;
    @Unique private float primitive$rightInhale,primitive$leftInhale;
    public boolean primitive$pipe(HumanoidArm arm){return (primitive$pipeArms&(arm==HumanoidArm.RIGHT?1:2))!=0;}
    public float primitive$inhale(HumanoidArm arm){return arm==HumanoidArm.RIGHT?primitive$rightInhale:primitive$leftInhale;}
    public void primitive$pipe(HumanoidArm arm,boolean held,float progress){int bit=arm==HumanoidArm.RIGHT?1:2;primitive$pipeArms=held?primitive$pipeArms|bit:primitive$pipeArms&~bit;if(arm==HumanoidArm.RIGHT)primitive$rightInhale=progress;else primitive$leftInhale=progress;}
}
