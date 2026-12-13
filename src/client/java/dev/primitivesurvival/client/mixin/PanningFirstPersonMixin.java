package dev.primitivesurvival.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.SandPanningItem;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class PanningFirstPersonMixin {
    @Unique private boolean primitive$panningPose;
    @Inject(method="submitArmWithItem",at=@At("HEAD"))
    private void primitive$shake(PlayerRenderState player,FirstPersonHandsAndItemsRenderState hands,float delta,float pitch,InteractionHand hand,float attack,ItemStack stack,float height,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        var avatar=player.avatarRenderState;
        primitive$panningPose=avatar!=null&&avatar.isUsingItem&&avatar.useItemHand==hand&&stack.getItem() instanceof SandPanningItem;
        if(!primitive$panningPose)return;
        float elapsed=Math.clamp(SandPanningItem.DURATION-hands.useItemRemainingTicks+delta-1,0,40);
        float wave=(float)(Math.sin(elapsed*Math.PI/10)*Math.sin(elapsed*Math.PI/40));
        int side=hand.asArm(avatar.mainArm)==HumanoidArm.RIGHT?1:-1;
        pose.pushPose();pose.translate(side*(-.18F+.04F*wave),.09F,-.02F);pose.rotateDegrees(Axis.ZP,side*6*wave);
    }
    @Inject(method="submitArmWithItem",at=@At("RETURN"))
    private void primitive$restore(PlayerRenderState player,FirstPersonHandsAndItemsRenderState hands,float delta,float pitch,InteractionHand hand,float attack,ItemStack stack,float height,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){
        if(primitive$panningPose){pose.popPose();primitive$panningPose=false;}
    }
}
