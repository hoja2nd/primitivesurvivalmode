package dev.primitivesurvival.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(LivingEntity.class)
public abstract class NpcKineticWearMixin {
    @WrapOperation(method="stabAttack",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean primitive$kineticWear(Entity target,ServerLevel level,DamageSource source,float damage,Operation<Boolean> original,@Local(argsOnly=true) EquipmentSlot slot){
        var owner=(LivingEntity)(Object)this;var used=owner.getItemBySlot(slot);boolean hit=original.call(target,level,source,damage);
        if(hit&&target instanceof LivingEntity living&&(owner instanceof dev.primitivesurvival.tribes.TribeNpc||owner instanceof WanderingTrader)&&!used.isEmpty()){
            used.postHurtEnemy(living,owner);
            if(used.isEmpty()&&owner instanceof dev.primitivesurvival.tribes.TribeNpc npc)npc.markMeleeWeaponExhausted();
        }
        return hit;
    }
}
