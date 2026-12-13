package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(AvatarRenderer.class)
public abstract class AtlatlAvatarMixin {
    @Inject(method="renderHand",at=@At("HEAD"))
    private void primitive$ordinaryFirstPersonHand(PoseStack pose,SubmitNodeCollector collector,int light,Identifier texture,ModelPart arm,boolean sleeve,CallbackInfo ci){
        var model=((AvatarRenderer<?>)(Object)this).getModel();
        boolean right=arm==model.rightArm;
        ((AtlatlElbowModel)model).primitive$armRig(right?HumanoidArm.RIGHT:HumanoidArm.LEFT).pose(false,0,sleeve);
        // Conjugate the local forearm roll through native renderHand's part transform.
        // Keep its wrist fixed and restore the caller's pose before any item is drawn.
        var initial=arm.getInitialPose();
        var cube=((ArmPartAccessor)(Object)arm).primitive$cubes().getFirst();
        float x=(cube.minX+cube.maxX)/32,y=cube.maxY/16,z=cube.minZ/16;
        float side=right?1:-1,tilt=side*.1F*180/(float)Math.PI;
        pose.pushPose();
        pose.translate(initial.x()/16,initial.y()/16,initial.z()/16);pose.rotateDegrees(Axis.ZP,tilt);
        pose.translate(x,y,z);pose.rotateDegrees(Axis.YP,side*90);pose.translate(-x,-y,-z);
        pose.rotateDegrees(Axis.ZP,-tilt);pose.translate(-initial.x()/16,-initial.y()/16,-initial.z()/16);
    }
    @Inject(method="renderHand",at=@At("TAIL"))
    private void primitive$restoreFirstPersonPose(PoseStack pose,SubmitNodeCollector collector,int light,Identifier texture,ModelPart arm,boolean sleeve,CallbackInfo ci){
        pose.popPose();
    }
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void primitive$motionState(Avatar entity,AvatarRenderState state,float delta,CallbackInfo ci){
        var visual=(AtlatlVisualState)state;
        for(var arm:HumanoidArm.values()){
            visual.primitive$atlatlPose(arm,entity instanceof Player player?AtlatlMotion.pose(player,arm,delta):AtlatlMotion.Pose.NONE);
            var held=arm==HumanoidArm.RIGHT?state.rightHandItemStack:state.leftHandItemStack;visual.primitive$torchGrip(arm,dev.primitivesurvival.fire.Torches.is(held)||StoneLampHolding.is(held));
        }
    }
    @Inject(method="getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/entity/HumanoidArm;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",at=@At("RETURN"),cancellable=true)
    private static void primitive$singleHandGrip(Avatar entity,HumanoidArm arm,CallbackInfoReturnable<HumanoidModel.ArmPose> cir){
        if(entity instanceof Player player&&AtlatlMotion.pose(player,arm,0).enabled())cir.setReturnValue(HumanoidModel.ArmPose.ITEM);
    }
}
