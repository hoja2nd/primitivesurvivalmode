package dev.primitivesurvival.mixin;
import dev.primitivesurvival.combat.CombatBalance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import dev.primitivesurvival.equipment.PlateArmor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
@Mixin(LivingEntity.class)
public abstract class CombatArmorMixin {
    // The vanilla integer getter rounds the gold half point away before the float damage calculation.
    @ModifyArg(method="getDamageAfterArmorAbsorb",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"),index=3)
    private float primitive$goldGreaves(float armor){
        var wearer=(LivingEntity)(Object)this;
        if(!wearer.getItemBySlot(EquipmentSlot.LEGS).is(PlateArmor.ITEMS.get("gold_greaves")))return armor;
        double points=wearer.getAttributeValue(Attributes.ARMOR);
        return points-armor==.5 ? armor+.5f : armor;
    }
    @WrapMethod(method="getDamageAfterArmorAbsorb")
    private float primitive$material(DamageSource source,float damage,Operation<Float> original){float factor=CombatBalance.contact((LivingEntity)(Object)this,source);return original.call(source,damage)*factor;}
}
