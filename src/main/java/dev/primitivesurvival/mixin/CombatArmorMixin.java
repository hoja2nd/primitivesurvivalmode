package dev.primitivesurvival.mixin;
import dev.primitivesurvival.combat.CombatBalance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
@Mixin(LivingEntity.class)
public abstract class CombatArmorMixin {
    @WrapMethod(method="getDamageAfterArmorAbsorb")
    private float primitive$material(DamageSource source,float damage,Operation<Float> original){float factor=CombatBalance.contact((LivingEntity)(Object)this,source);return original.call(source,damage)*factor;}
}
