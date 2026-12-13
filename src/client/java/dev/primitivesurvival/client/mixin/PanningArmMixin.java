package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.SandPanningItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class PanningArmMixin {
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",at=@At("TAIL"))
    private void primitive$shakeArm(HumanoidRenderState state,CallbackInfo ci){
        if(!state.isUsingItem)return;var arm=state.useItemHand.asArm(state.mainArm);
        var held=arm==HumanoidArm.RIGHT?state.rightHandItemStack:state.leftHandItemStack;
        if(!(held.getItem() instanceof SandPanningItem))return;
        float elapsed=Math.clamp(state.ticksUsingItem,0,40),wave=(float)(Math.sin(elapsed*Math.PI/10)*Math.sin(elapsed*Math.PI/40));
        var part=arm==HumanoidArm.RIGHT?rightArm:leftArm;int side=arm==HumanoidArm.RIGHT?1:-1;
        part.xRot=-.95F+wave*.05F;part.yRot=side*(-.15F+wave*.08F);part.zRot=side*(.08F+wave*.06F);
    }
}
