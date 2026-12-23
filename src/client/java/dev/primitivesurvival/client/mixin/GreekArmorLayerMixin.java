package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.GreekUpperArmorModels;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HumanoidArmorLayer.class)
public abstract class GreekArmorLayerMixin {
    @Unique private HumanoidModel<HumanoidRenderState> primitive$greaves;
    @Unique private HumanoidModel<HumanoidRenderState> primitive$bracelet;
    @Unique private HumanoidModel<HumanoidRenderState> primitive$helmet;
    @Unique private HumanoidModel<HumanoidRenderState> primitive$cuirass;
    @Inject(method="getArmorModel",at=@At("RETURN"),cancellable=true)
    private void primitive$userShell(HumanoidRenderState state,EquipmentSlot slot,CallbackInfoReturnable<HumanoidModel<?>> ci){
        if(state.isBaby)return;
        if(slot==EquipmentSlot.LEGS && (dev.primitivesurvival.equipment.PlateArmor.isGreaves(state.legsEquipment)
                || state.legsEquipment.is(net.minecraft.world.item.Items.NETHERITE_LEGGINGS))) {
            if(primitive$greaves==null)primitive$greaves=GreekUpperArmorModels.create(slot);
            ci.setReturnValue(primitive$greaves);
            return;
        }
        if(slot==EquipmentSlot.FEET && state.feetEquipment.is(dev.primitivesurvival.ModItems.GOLD_BRACELET)) {
            if(primitive$bracelet==null)primitive$bracelet=GreekUpperArmorModels.create(slot);
            ci.setReturnValue(primitive$bracelet);
            return;
        }
        var item=slot==EquipmentSlot.HEAD?state.headEquipment:slot==EquipmentSlot.CHEST?state.chestEquipment:net.minecraft.world.item.ItemStack.EMPTY;
        if(!GreekUpperArmorModels.applies(item,slot))return;
        if(slot==EquipmentSlot.HEAD){if(primitive$helmet==null)primitive$helmet=GreekUpperArmorModels.create(slot);ci.setReturnValue(primitive$helmet);}
        else {if(primitive$cuirass==null)primitive$cuirass=GreekUpperArmorModels.create(slot);ci.setReturnValue(primitive$cuirass);}
    }
}
