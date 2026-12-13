package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.primitivesurvival.combat.CombatBalance;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.*;

@Mixin(Player.class)
public abstract class LongswordSweepMixin {
    @Shadow protected abstract float getEnchantedDamage(Entity target,float damage,DamageSource source);
    @WrapMethod(method="doSweepAttack")
    private void primitive$controlledSweep(Entity primary,float baseDamage,DamageSource source,float strength,Operation<Void> original){
        var player=(Player)(Object)this;var weapon=player.getMainHandItem();
        if(!weapon.is(CombatBalance.LONGSWORDS)){original.call(primary,baseDamage,source,strength);return;}
        if(!(player.level() instanceof ServerLevel world))return;
        world.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.PLAYER_ATTACK_SWEEP,player.getSoundSource(),1,1);
        float damage=CombatBalance.sweepDamage(weapon)+(float)player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO)*baseDamage;
        var targets=world.getEntitiesOfClass(LivingEntity.class,primary.getBoundingBox().inflate(1,.25,1),e->e!=player&&e!=primary&&!player.isAlliedTo(e)&&!(e instanceof ArmorStand stand&&stand.isMarker())&&player.distanceToSqr(e)<9&&CombatBalance.inFront(player,e)&&player.hasLineOfSight(e));
        targets.sort(Comparator.comparingDouble((LivingEntity e)->player.distanceToSqr(e)).thenComparingInt(Entity::getId));
        for(var target:targets.stream().limit(2).toList()){
            float actual=getEnchantedDamage(target,damage,source)*strength;
            if(target.hurtServer(world,source,actual)){
                // Native hurt already adds .4, then this impulse halves the existing motion.
                // .4/2+.55=.75, exactly1.25x the old .4/2+.4=.6 along the attack direction.
                target.knockback(.55F,Mth.sin(player.getYRot()*(float)(Math.PI/180)),-Mth.cos(player.getYRot()*(float)(Math.PI/180)),source,actual);
                EnchantmentHelper.doPostAttackEffects(world,target,source);
            }
        }
        double dx=-Mth.sin(player.getYRot()*(float)(Math.PI/180)),dz=Mth.cos(player.getYRot()*(float)(Math.PI/180));
        world.sendParticles(ParticleTypes.SWEEP_ATTACK,player.getX()+dx,player.getY(.5),player.getZ()+dz,0,dx,0,dz,0);
    }
}
