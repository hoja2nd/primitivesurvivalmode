package dev.primitivesurvival.mixin;

import dev.primitivesurvival.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Preserve the native slot index and saved contents. Restrict new equips on players only. */
@Mixin(Equippable.class)
public abstract class BraceletSlotMixin {
    @Inject(method="canBeEquippedBy", at=@At("HEAD"), cancellable=true)
    private void primitive$braceletOnly(Holder<EntityType<?>> wearer, CallbackInfoReturnable<Boolean> result) {
        var equipment = (Equippable)(Object)this;
        if (equipment.slot()==EquipmentSlot.FEET && wearer.value()==EntityTypes.PLAYER
                && !equipment.assetId().filter(ModItems.BRACELET_ASSET::equals).isPresent()) result.setReturnValue(false);
    }
}
