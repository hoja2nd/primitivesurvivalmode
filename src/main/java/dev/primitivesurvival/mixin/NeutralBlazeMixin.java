package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.PiglinMarket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Blaze.class)
public abstract class NeutralBlazeMixin extends Monster implements PiglinMarket.Defender {
    @Unique private long primitive$defendUntil;

    protected NeutralBlazeMixin(EntityType<? extends Monster> type,Level level) { super(type,level); }

    @Inject(method="registerGoals",at=@At("TAIL"))
    private void primitive$neutral(CallbackInfo ci) {
        // Retain flight, wandering and the native attack goal. No player scan or chained blaze alerts.
        targetSelector.removeAllGoals(goal->goal instanceof NearestAttackableTargetGoal<?> || goal instanceof HurtByTargetGoal);
    }

    @Override public void primitive$defend(LivingEntity attacker) {
        if (!canAttack(attacker)) return;
        primitive$defendUntil=level().getGameTime()+600;
        setTarget(attacker);
    }

    @Inject(method="customServerAiStep",at=@At("HEAD"))
    private void primitive$disengage(ServerLevel level,CallbackInfo ci) {
        var target=getTargetUnchecked();
        if(target==null) return;
        double range=getAttributeValue(Attributes.FOLLOW_RANGE);
        if(level.getGameTime()>=primitive$defendUntil || !target.isAlive() || target.level()!=level
            || getTarget()==null || distanceToSqr(target)>range*range) setTarget(null);
    }
}
