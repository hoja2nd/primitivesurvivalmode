package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.TribeNpc;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Mob.class)
public abstract class TribeThreatTargetMixin {
    @Unique private LivingEntity primitive$previousTarget;
    @Inject(method="getAmbientSoundInterval",at=@At("HEAD"),cancellable=true)
    private void primitive$quietNpcs(CallbackInfoReturnable<Integer> cir){if((Object)this instanceof TribeNpc||(Object)this instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader)cir.setReturnValue(1200);}
    // Brain-driven mobs can expose their attack memory without calling setTarget.
    @Inject(method="serverAiStep",at=@At("HEAD"))
    private void primitive$announceBrainAttack(CallbackInfo ci){var attacker=(Mob)(Object)this;if(attacker.getTarget() instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader trader)((dev.primitivesurvival.tribes.RoamingTraderAccess)trader).roaming().targetedBy(attacker);}
    @Inject(method="setTarget",at=@At("HEAD"))
    private void primitive$rememberTarget(LivingEntity target,CallbackInfo ci){primitive$previousTarget=((Mob)(Object)this).getTarget();}
    @Inject(method="setTarget",at=@At("TAIL"))
    private void primitive$announceAttack(LivingEntity target,CallbackInfo ci){
        var attacker=(Mob)(Object)this;if(target==primitive$previousTarget||attacker.getTarget()!=target||attacker.level().isClientSide()||!attacker.level().getServer().isSameThread())return;
        if(target instanceof TribeNpc victim)victim.targetedBy(attacker);
        else if(target instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader trader)((dev.primitivesurvival.tribes.RoamingTraderAccess)trader).roaming().targetedBy(attacker);
    }
}
