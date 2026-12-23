package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.combat.MetalWeapons;
import net.minecraft.util.RandomSource;
import dev.primitivesurvival.dimensions.PiglinArchery;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Piglin.class)
public abstract class PiglinArmorMixin {
    @ModifyExpressionValue(method="createSpawnWeapon",at=@At(value="FIELD",target="Lnet/minecraft/world/item/Items;GOLDEN_SWORD:Lnet/minecraft/world/item/Item;"))
    private Item primitive$sword(Item original){return MetalWeapons.goldSword();}

    @ModifyExpressionValue(method="createSpawnWeapon",at=@At(value="FIELD",target="Lnet/minecraft/world/item/Items;GOLDEN_SPEAR:Lnet/minecraft/world/item/Item;"))
    private Item primitive$spear(Item original){return MetalWeapons.goldSpear();}

    @Inject(method="finalizeSpawn",at=@At("RETURN"))
    private void primitive$kit(CallbackInfoReturnable<SpawnGroupData> cir) {
        dev.primitivesurvival.dimensions.PiglinEquipment.finishSpawn((Piglin)(Object)this);
    }

    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void primitive$saveKit(ValueOutput out,CallbackInfo ci) {
        out.putBoolean("PrimitiveFiniteArrows",true);
    }

    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void primitive$loadKit(ValueInput in,CallbackInfo ci) {
        var pig=(Piglin)(Object)this;
        var helmet=pig.getItemBySlot(EquipmentSlot.HEAD);
        if(!helmet.isEmpty() && !pig.level().isClientSide()) {
            var left=pig.getInventory().addItem(helmet.copy());
            if(!left.isEmpty()) left=((dev.primitivesurvival.dimensions.PiglinMarket.Partner)pig).primitive$inventory().savings.addItem(left);
            pig.setItemSlot(EquipmentSlot.HEAD,left);
        }
        if(!in.getBooleanOr("PrimitiveFiniteArrows",false)) PiglinArchery.equip(pig);
        if(pig.getMainHandItem().is(Items.CROSSBOW)) PiglinArchery.checkWeapon(pig);
    }

    @Inject(method="performRangedAttack",at=@At("RETURN"))
    private void primitive$swap(CallbackInfo ci) {
        PiglinArchery.checkWeapon((Piglin)(Object)this);
    }

    @Inject(method="canReplaceCurrentItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",at=@At("HEAD"),cancellable=true)
    private void primitive$noHelmet(ItemStack candidate,ItemStack old,EquipmentSlot slot,CallbackInfoReturnable<Boolean> cir) {
        if(slot==EquipmentSlot.HEAD) cir.setReturnValue(false);
    }

    /** Keep the chestplate roll and its random sequence. */
    @Inject(method="maybeWearArmor",at=@At("HEAD"),cancellable=true)
    private void primitive$spawnArmor(EquipmentSlot slot,ItemStack stack,RandomSource random,CallbackInfo ci) {
        if (slot==EquipmentSlot.HEAD || (slot==EquipmentSlot.LEGS && stack.is(Items.GOLDEN_LEGGINGS))
            || (slot==EquipmentSlot.FEET && stack.is(Items.GOLDEN_BOOTS))) {
            random.nextFloat(); // keep the order of subsequent equipment rolls
            ci.cancel();
        }
    }
}
