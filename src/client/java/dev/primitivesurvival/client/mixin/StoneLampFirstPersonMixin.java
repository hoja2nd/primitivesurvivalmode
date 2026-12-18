package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
// Both mixins insert at HEAD. Apply this one first so Iris's default-priority
// pass filter runs before the cancellable lamp override, even after a cold start.
@Mixin(value=FirstPersonHandsAndItemsRenderer.class,priority=1100)
public abstract class StoneLampFirstPersonMixin {
    @Unique private ItemModelResolver primitive$lamps;
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void primitive$heldBowl(PlayerRenderState player,FirstPersonHandsAndItemsRenderState hands,float delta,float pitch,InteractionHand hand,float attack,ItemStack stack,float height,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        var avatar=player.avatarRenderState;if(avatar==null||hands.isScoping||!StoneLampHolding.is(stack))return;var arm=hand.asArm(avatar.mainArm);var actual=arm==HumanoidArm.RIGHT?avatar.rightHandItemStack:avatar.leftHandItemStack;if(!StoneLampHolding.is(actual))return;
        var mc=Minecraft.getInstance();var render=mc.gameRenderer.gameRenderState();pose.pushPose();StoneLampHolding.palm(pose,com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(),render.levelRenderState.cameraRenderState.hudFov,(float)render.windowRenderState.width/render.windowRenderState.height,arm,attack,height);
        if(!avatar.isInvisible){var skin=FirstPersonGripArm.get(avatar.skin.model()==net.minecraft.world.entity.player.PlayerModelType.SLIM,arm);pose.pushPose();StoneLampHolding.skin(pose);skin.alignWrist(pose);collector.submitModel(skin,new FirstPersonGripArm.Pose(arm==HumanoidArm.RIGHT?avatar.showRightSleeve:avatar.showLeftSleeve),pose,skin.renderType(avatar.skin.body().texturePath()),light,OverlayTexture.NO_OVERLAY,-1,null,0);pose.popPose();}
        if(primitive$lamps==null)primitive$lamps=new ItemModelResolver(mc.getModelManager());var item=new ItemStackRenderState();primitive$lamps.updateForLiving(item,actual,arm==HumanoidArm.RIGHT?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,mc.player);item.submit(pose,collector,light,OverlayTexture.NO_OVERLAY,0);pose.popPose();ci.cancel();
    }
}
