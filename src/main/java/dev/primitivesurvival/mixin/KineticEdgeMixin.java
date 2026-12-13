package dev.primitivesurvival.mixin;
import dev.primitivesurvival.combat.Sharpening;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.KineticWeapon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(KineticWeapon.class)
public abstract class KineticEdgeMixin {
    @ModifyArg(method="damageEntities",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;stabAttack(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/Entity;FZZZ)Z"),index=2)
    private float primitive$sharpenedCharge(float damage,@Local(argsOnly=true) ItemStack stack){return damage+(Sharpening.eligible(stack)&&Sharpening.remaining(stack)>0?1:0);}
}
