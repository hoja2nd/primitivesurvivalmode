package dev.primitivesurvival.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MeleeAttackGoal.class)
public abstract class MountedTargetMeleeMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow protected abstract boolean isTimeToAttack();
    @Shadow protected abstract void resetAttackCooldown();
    @Inject(method="checkAndPerformAttack",at=@At("HEAD"),cancellable=true)
    private void primitive$attackReachableMount(LivingEntity target,CallbackInfo ci){
        if(!isTimeToAttack()||mob.isWithinMeleeAttackRange(target)||!(target.getVehicle() instanceof Mob mount)
            ||!mount.isAlive()||mob.isPassengerOfSameVehicle(mount)||!(mob.level() instanceof ServerLevel world))return;
        if(mob.isWithinMeleeAttackRange(mount)&&mob.getSensing().hasLineOfSight(mount)){
            resetAttackCooldown();mob.swingForAttack(InteractionHand.MAIN_HAND);mob.doHurtTarget(world,mount);ci.cancel();
        }
    }
}
