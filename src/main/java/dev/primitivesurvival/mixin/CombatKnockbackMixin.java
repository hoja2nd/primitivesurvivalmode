package dev.primitivesurvival.mixin;
import dev.primitivesurvival.CombatRules;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(LivingEntity.class)
public abstract class CombatKnockbackMixin {
    @ModifyVariable(method="knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private double primitive$lessKnockback(double power){return power*CombatRules.KNOCKBACK_SCALE;}
}
