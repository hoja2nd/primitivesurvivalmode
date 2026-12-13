package dev.primitivesurvival.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class AtlatlFirstPersonMixin {
    @Unique private ItemModelResolver primitive$gripResolver;
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void primitive$referenceGrip(PlayerRenderState player,FirstPersonHandsAndItemsRenderState hands,float delta,float pitch,InteractionHand hand,float attack,ItemStack stack,float height,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        var avatar=player.avatarRenderState;
        if(avatar==null||hands.isScoping||!AtlatlMotion.launcher(stack))return;
        var arm=hand.asArm(avatar.mainArm);var motion=((AtlatlVisualState)avatar).primitive$atlatlPose(arm);
        if(!motion.enabled())return;
        var held=arm==HumanoidArm.RIGHT?avatar.rightHandItemStack:avatar.leftHandItemStack;
        if(!AtlatlMotion.launcher(held))return;
        pose.pushPose();
        var render=net.minecraft.client.Minecraft.getInstance().gameRenderer.gameRenderState();
        var camera=render.levelRenderState.cameraRenderState;
        // Iris renders hands in view space with an identity model-view; vanilla uses
        // the camera rotation. Use the active hand pass rather than world-camera yaw.
        FirstPersonJavelinPose.wrist(pose,com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(),camera.hudFov,(float)render.windowRenderState.width/render.windowRenderState.height,arm,motion,attack,height);
        if(!avatar.isInvisible){
            var model=FirstPersonGripArm.get(avatar.skin.model()==net.minecraft.world.entity.player.PlayerModelType.SLIM,arm);
            // This fixed skin orientation contains no independent charge/throw rotation.
            pose.pushPose();FirstPersonGripArm.orient(pose,arm);model.alignWrist(pose);
            collector.submitModel(model,new FirstPersonGripArm.Pose(arm==HumanoidArm.RIGHT?avatar.showRightSleeve:avatar.showLeftSleeve),pose,model.renderType(avatar.skin.body().texturePath()),light,OverlayTexture.NO_OVERLAY,-1,null,0);
            pose.popPose();
        }
        // Native equip caching retains the old loaded picture until the hand is lowered.
        // Resolve this immutable extracted stack so the dart leaves the hand on the confirmed shot.
        if(primitive$gripResolver==null)primitive$gripResolver=new ItemModelResolver(net.minecraft.client.Minecraft.getInstance().getModelManager());
        var rendered=new ItemStackRenderState();
        primitive$gripResolver.updateForTopItem(rendered,held,arm==HumanoidArm.RIGHT?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,null,null,0);
        FirstPersonJavelinPose.itemGrip(pose,arm);
        rendered.submit(pose,collector,light,OverlayTexture.NO_OVERLAY,0);
        pose.popPose();ci.cancel();
    }
}
