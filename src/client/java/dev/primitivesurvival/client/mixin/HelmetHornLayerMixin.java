package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.HelmetHornModels;
import dev.primitivesurvival.client.TrophyFurModels;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HumanoidArmorLayer.class)
public abstract class HelmetHornLayerMixin {
    @Shadow private HumanoidModel<?> getArmorModel(HumanoidRenderState state,EquipmentSlot slot){throw new AssertionError();}
    @Inject(method="submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",at=@At("RETURN"))
    private void primitive$horns(PoseStack pose,SubmitNodeCollector collector,int light,HumanoidRenderState state,float yaw,float pitch,CallbackInfo ci){
        var armor=getArmorModel(state,EquipmentSlot.HEAD);
        dev.primitivesurvival.client.BraceletGemLayer.submit(pose,collector,light,state);
        HelmetHornModels.submit(pose,collector,light,state,armor);
        TrophyFurModels.submit(pose,collector,light,state,armor);
    }
}
