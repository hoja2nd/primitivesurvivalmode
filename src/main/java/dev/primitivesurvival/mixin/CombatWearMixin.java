package dev.primitivesurvival.mixin;
import dev.primitivesurvival.combat.CombatBalance;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(ItemStack.class)
public abstract class CombatWearMixin {
    @ModifyArg(method="postHurtEnemy",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"),index=0)
    private int primitive$hardTargetWear(int amount,@Local(argsOnly=true,ordinal=0) LivingEntity target){return CombatBalance.meleeWear((ItemStack)(Object)this,target,amount);}
}
