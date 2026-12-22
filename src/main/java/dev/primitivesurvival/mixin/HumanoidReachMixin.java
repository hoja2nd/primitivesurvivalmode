package dev.primitivesurvival.mixin;

import dev.primitivesurvival.combat.HumanoidReach;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class HumanoidReachMixin {
    @Inject(method="isWithinMeleeAttackRange", at=@At("HEAD"), cancellable=true)
    private void primitive$survivalReach(LivingEntity target, CallbackInfoReturnable<Boolean> result) {
        var attacker = (Mob)(Object)this;
        if (HumanoidReach.applies(attacker)) result.setReturnValue(HumanoidReach.reaches(attacker, target));
    }
}
