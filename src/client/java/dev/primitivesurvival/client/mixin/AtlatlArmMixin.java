package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HumanoidModel.class)
public abstract class AtlatlArmMixin {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Unique private ArticulatedArm primitive$rightTorchArmor,primitive$leftTorchArmor;
    @Unique private static boolean primitive$torchNpc(HumanoidRenderState state){return state instanceof TribeRenderer.State||state instanceof RoamingTraderRenderer.State;}
    @Unique private ArticulatedArm primitive$npcRig(HumanoidArm side,ModelPart arm,boolean needed){
        var rig=side==HumanoidArm.RIGHT?primitive$rightTorchArmor:primitive$leftTorchArmor;
        if(rig==null&&needed){rig=new ArticulatedArm(arm,true);if(side==HumanoidArm.RIGHT)primitive$rightTorchArmor=rig;else primitive$leftTorchArmor=rig;}return rig;
    }
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",at=@At("TAIL"))
    private void primitive$throwArm(HumanoidRenderState state,CallbackInfo ci){
        if(primitive$torchNpc(state)){
            for(var side:HumanoidArm.values()){
                var arm=side==HumanoidArm.RIGHT?rightArm:leftArm;
                if (arm.isEmpty()) continue;
                var held=side==HumanoidArm.RIGHT?state.rightHandItemStack:state.leftHandItemStack;
                boolean torch=dev.primitivesurvival.fire.Torches.is(held);var rig=primitive$npcRig(side,arm,torch);
                if(rig==null)continue;rig.pose(torch,(float)Math.PI/2,false);
                if(torch)arm.xRot=arm.yRot=arm.zRot=0;
            }return;
        }
        if(!(state instanceof AtlatlVisualState visual))return;
        for(var side:HumanoidArm.values()){
            var motion=visual.primitive$atlatlPose(side);
            boolean torch=visual.primitive$torchGrip(side);
            boolean pipeHeld=state instanceof PipeVisualState pipe&&pipe.primitive$pipe(side);
            var avatar=(net.minecraft.client.renderer.entity.state.AvatarRenderState)state;
            var arm=side==HumanoidArm.RIGHT?rightArm:leftArm;
            // Horn and other head-only layers share humanoid animation but have no arm mesh.
            if (arm.isEmpty()) continue;
            ArticulatedArm rig;
            if((Object)this instanceof AtlatlElbowModel rigModel)rig=rigModel.primitive$armRig(side);
            else {
                // Native armor models have their own arm geometry; split it only for the torch pose.
                rig=side==HumanoidArm.RIGHT?primitive$rightTorchArmor:primitive$leftTorchArmor;
                if(rig==null&&!torch&&!pipeHeld)continue;
                if(rig==null){rig=new ArticulatedArm(arm);if(side==HumanoidArm.RIGHT)primitive$rightTorchArmor=rig;else primitive$leftTorchArmor=rig;}
                rig.pose(torch||pipeHeld,(float)Math.PI/2,false);
                if(!torch&&!pipeHeld)continue;
            }
            if(state instanceof PipeVisualState pipe&&pipe.primitive$pipe(side)){
                rig.pose(true,(float)Math.PI/2,side==HumanoidArm.RIGHT?avatar.showRightSleeve:avatar.showLeftSleeve);
                float t=pipe.primitive$inhale(side),sign=side==HumanoidArm.RIGHT?1:-1;
                arm.xRot=-.12F-.68F*t;arm.yRot=-sign*.4F*t;arm.zRot=sign*(.08F+.12F*t);if(t<0){float down=-t;rig.pose(true,(float)Math.PI/2*(1-down),side==HumanoidArm.RIGHT?avatar.showRightSleeve:avatar.showLeftSleeve);arm.xRot=-.12F*(1-down);arm.yRot=0;arm.zRot=sign*.08F*(1-down);}continue;
            }
            if((Object)this instanceof AtlatlElbowModel)rig.pose(torch||motion.enabled(),torch?(float)Math.PI/2:motion.elbowRadians(),side==HumanoidArm.RIGHT?avatar.showRightSleeve:avatar.showLeftSleeve);
            if(torch){arm.xRot=arm.yRot=arm.zRot=0;continue;}
            if(!motion.enabled())continue;
            float sign=side==HumanoidArm.RIGHT?1:-1;
            arm.xRot=-1.7F*motion.windup()-1.3F*motion.stroke();
            arm.yRot=sign*(-.12F-.12F*motion.windup()+.18F*motion.stroke());
            arm.zRot=sign*(.08F+.22F*motion.windup()-.08F*motion.stroke());
        }
    }
    @Inject(method="translateToHand(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",at=@At("TAIL"))
    private void primitive$npcTorchWrist(HumanoidRenderState state,HumanoidArm side,PoseStack pose,CallbackInfo ci){if(primitive$torchNpc(state)){var rig=primitive$npcRig(side,side==HumanoidArm.RIGHT?rightArm:leftArm,false);if(rig!=null)rig.handTransform(pose);}}
}
