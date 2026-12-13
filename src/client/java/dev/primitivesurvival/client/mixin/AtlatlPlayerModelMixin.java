package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerModel.class)
public abstract class AtlatlPlayerModelMixin implements AtlatlElbowModel {
    @Unique private ArticulatedArm primitive$rightRig,primitive$leftRig;
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$splitArms(ModelPart root,boolean slim,CallbackInfo ci){
        var model=(PlayerModel)(Object)this;
        primitive$rightRig=new ArticulatedArm(model.rightArm);primitive$leftRig=new ArticulatedArm(model.leftArm);
    }
    public ArticulatedArm primitive$armRig(HumanoidArm arm){return arm==HumanoidArm.RIGHT?primitive$rightRig:primitive$leftRig;}
    @Inject(method="translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",at=@At("TAIL"))
    private void primitive$followWrist(AvatarRenderState state,HumanoidArm arm,PoseStack pose,CallbackInfo ci){primitive$armRig(arm).handTransform(pose);}
}
