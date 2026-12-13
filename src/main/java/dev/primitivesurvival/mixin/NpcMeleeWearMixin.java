package dev.primitivesurvival.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
/** Native Mob omits melee durability. Human NPC combat uses the same successful-hit wear as players. */
@Mixin(Mob.class)
public abstract class NpcMeleeWearMixin {
    @WrapMethod(method="doHurtTarget")
    private boolean primitive$humanWeaponWear(ServerLevel level,Entity target,Operation<Boolean> original){
        var mob=(Mob)(Object)this;var used=mob.getWeaponItem();boolean hit=original.call(level,target);
        if(hit&&target instanceof LivingEntity living&&(mob instanceof dev.primitivesurvival.tribes.TribeNpc||mob instanceof WanderingTrader)&&!used.isEmpty()){
            used.postHurtEnemy(living,mob);
            if(used.isEmpty()&&mob instanceof dev.primitivesurvival.tribes.TribeNpc npc)npc.markMeleeWeaponExhausted();
        }
        return hit;
    }
}
