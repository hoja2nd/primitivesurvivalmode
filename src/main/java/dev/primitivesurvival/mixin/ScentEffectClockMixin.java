package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.ScentMasking;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public abstract class ScentEffectClockMixin {
    @Shadow @Final private Holder<MobEffect> effect;
    @Shadow private int duration;
    @Inject(method="tickServer",at=@At("HEAD"))
    private void primitive$wallClock(ServerLevel level,LivingEntity target,Runnable update,CallbackInfoReturnable<Boolean> cir){
        if(effect.equals(ScentMasking.EFFECT)&&target instanceof Player player){
            long left=ScentMasking.remaining(player,System.currentTimeMillis());
            // Native tick subtracts one next. Keep a live deadline active even with accelerated ticks.
            duration=left>0?Math.max(2,(int)((left+49)/50)):0;
        }
    }
}
