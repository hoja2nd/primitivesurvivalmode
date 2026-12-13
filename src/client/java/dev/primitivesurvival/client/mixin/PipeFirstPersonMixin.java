package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.tobacco.Tobacco;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class PipeFirstPersonMixin {
    @Unique private ItemModelResolver primitive$pipeResolver;
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void primitive$pipeHand(PlayerRenderState player,FirstPersonHandsAndItemsRenderState hands,float delta,float pitch,InteractionHand hand,float attack,ItemStack stack,float height,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        var avatar=player.avatarRenderState;if(avatar==null||hands.isScoping||!Tobacco.is(stack))return;var arm=hand.asArm(avatar.mainArm);float side=arm==HumanoidArm.RIGHT?1:-1;float inhale=((PipeVisualState)avatar).primitive$inhale(arm);
        var render=net.minecraft.client.Minecraft.getInstance().gameRenderer.gameRenderState();float fov=render.levelRenderState.cameraRenderState.hudFov;float scale=(float)Math.tan(Math.toRadians(fov)*.5)/(float)Math.tan(Math.toRadians(35));
        // Anchor in the actual active hand pass: native has a view rotation, Iris uses identity.
        float draw=Math.max(0,inhale),lower=Math.max(0,-inhale);
        var anchor=new Vector3f(side*(.40F-.24F*draw)*scale,(-.26F+.15F*draw-.35F*height-.45F*lower)*scale,(-.72F+.25F*draw)*scale);
        var active=net.minecraft.client.Minecraft.getInstance().player;boolean steady=active!=null&&Tobacco.inhaling(active)&&active.getUsedItemHand()==hand;
        pose.pushPose();PipeMotion.anchor(pose,com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(),anchor,steady);pose.scale(scale,scale,scale);pose.rotateDegrees(Axis.YP,-side*12);
        if(!avatar.isInvisible){var model=FirstPersonGripArm.get(avatar.skin.model()==net.minecraft.world.entity.player.PlayerModelType.SLIM,arm);pose.pushPose();FirstPersonGripArm.orient(pose,arm);model.alignWrist(pose);collector.submitModel(model,new FirstPersonGripArm.Pose(arm==HumanoidArm.RIGHT?avatar.showRightSleeve:avatar.showLeftSleeve),pose,model.renderType(avatar.skin.body().texturePath()),light,OverlayTexture.NO_OVERLAY,-1,null,0);pose.popPose();}
        var client=net.minecraft.client.Minecraft.getInstance();if(primitive$pipeResolver==null)primitive$pipeResolver=new ItemModelResolver(client.getModelManager());var rendered=new ItemStackRenderState();primitive$pipeResolver.updateForTopItem(rendered,stack,arm==HumanoidArm.RIGHT?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,client.level,client.player,0);
        // Upright bowl on the fist; the stem points back toward the actual hand camera.
        rendered.submit(pose,collector,light,OverlayTexture.NO_OVERLAY,0);pose.popPose();ci.cancel();
    }
}
