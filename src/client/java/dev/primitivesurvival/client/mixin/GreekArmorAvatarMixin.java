package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.GreekUpperArmorModels;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class GreekArmorAvatarMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void primitive$helmetOverHair(Avatar entity,AvatarRenderState state,float delta,CallbackInfo ci){
        // The reference mannequin has no skin hat layer; a bulky skin overlay must not pierce the fitted helmet.
        if(GreekUpperArmorModels.applies(state.headEquipment,EquipmentSlot.HEAD))state.showHat=false;
    }
}
