package dev.primitivesurvival.mixin;

import dev.primitivesurvival.brewing.DelayedDamage;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class HerbalDamageMixin {
    @ModifyArg(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"),index=0)
    private float primitive$deferHealth(float health){return DelayedDamage.healthAfterHit((LivingEntity)(Object)this,health);}
    @Inject(method="tick",at=@At("TAIL"))
    private void primitive$payDebt(CallbackInfo ci){DelayedDamage.tick((LivingEntity)(Object)this);}
}
