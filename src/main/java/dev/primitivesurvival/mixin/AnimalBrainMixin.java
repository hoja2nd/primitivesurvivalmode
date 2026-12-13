package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

@Mixin(Mob.class)
public abstract class AnimalBrainMixin implements AnimalBrainAccess {
    @Shadow protected GoalSelector goalSelector;
    @Shadow protected GoalSelector targetSelector;
    @Unique private AnimalBrain primitive$animalBrain;
    @Override public AnimalBrain primitive$brain(){return primitive$animalBrain;}
    @Override public void primitive$brain(AnimalBrain value){primitive$animalBrain=value;}
    @Override public GoalSelector primitive$goals(){return goalSelector;}
    @Override public GoalSelector primitive$targets(){return targetSelector;}
    @Inject(method="serverAiStep",at=@At("HEAD"))
    private void primitive$ecology(CallbackInfo ci){if((Object)this instanceof PathfinderMob mob)AnimalBrain.tick(mob);}
    @WrapWithCondition(method="serverAiStep",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Mob;customServerAiStep(Lnet/minecraft/server/level/ServerLevel;)V"))
    private boolean primitive$singleLocomotion(Mob mob,net.minecraft.server.level.ServerLevel level){return AnimalBrain.runNativeBrain(mob);}
    @Inject(method="setTarget",at=@At("HEAD"),cancellable=true)
    private void primitive$retainPursuit(LivingEntity target,CallbackInfo ci){
        // Native neutral anger expiry/Peaceful cleanup must not erase the retained territorial pursuit.
        if(target==null&&primitive$animalBrain!=null&&primitive$animalBrain.retainsPlayerTarget())ci.cancel();
    }
    @Inject(method="canAttack",at=@At("RETURN"),cancellable=true)
    private void primitive$naturalThreats(LivingEntity target,CallbackInfoReturnable<Boolean> cir){
        if((Object)this instanceof PathfinderMob neutral&&target instanceof Player&&!AnimalBrain.permitsPlayerAttack(neutral,target)){cir.setReturnValue(false);return;}
        if(!cir.getReturnValue()&&(Object)this instanceof PathfinderMob mob&&target instanceof Player&&mob.level().getDifficulty()==Difficulty.PEACEFUL
            &&AnimalBrain.attacksInPeaceful(mob)&&target.canBeSeenAsEnemy()&&!AnimalBrain.friendly(mob,target))cir.setReturnValue(true);
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void primitive$save(ValueOutput out,CallbackInfo ci){if(primitive$animalBrain!=null)primitive$animalBrain.save(out);}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void primitive$load(ValueInput in,CallbackInfo ci){
        if((Object)this instanceof PathfinderMob mob){var brain=AnimalBrain.attach(mob);if(brain!=null)brain.load(in);}
    }
}
