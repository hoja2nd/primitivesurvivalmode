package dev.primitivesurvival.mounts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

/** Recoverable physical projectile; one server-side drop on impact or reaching its range. */
public final class BolaEntity extends ThrowableItemProjectile {
    private double distance;
    private boolean creative;
    private boolean transferred;
    public BolaEntity(EntityType<? extends BolaEntity> type,Level level){super(type,level);}
    public BolaEntity(Level level,LivingEntity owner,ItemStack stack){super(Mounts.BOLA_TYPE,owner,level,stack);creative=owner instanceof net.minecraft.world.entity.player.Player p&&p.hasInfiniteMaterials();}
    @Override protected Item getDefaultItem(){return Mounts.BOLA;}
    @Override public void tick(){var before=position();super.tick();if(level().isClientSide()||isRemoved())return;distance+=position().distanceTo(before);if(distance>=MountRules.get().range()||tickCount>100)release();}
    @Override protected void onHitEntity(EntityHitResult hit){
        if(level() instanceof ServerLevel world&&hit.getEntity() instanceof LivingEntity living)living.hurtServer(world,damageSources().thrown(this,getOwner()),2);
        if(level() instanceof ServerLevel&&hit.getEntity() instanceof AbstractHorse h&&Mounts.supports(h))transferred=Mounts.state(h).capture(creative?ItemStack.EMPTY:getItem());
        if(level() instanceof ServerLevel&&hit.getEntity() instanceof Mob mob&&mob.isAlive()){
            if(!(mob instanceof AbstractHorse h&&Mounts.supports(h)&&Mounts.state(h).captured())){
                var slow=new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS,60,1,false,false,true);
                if(!mob.addEffect(slow,getOwner())&&!mob.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS))mob.forceAddEffect(slow,getOwner());
            }
            BolaBindings.bind(mob);
        }
    }
    @Override protected void onHit(HitResult hit){super.onHit(hit);if(!level().isClientSide())release();}
    private void release(){if(isRemoved())return;if(!creative&&!transferred&&level() instanceof ServerLevel world)spawnAtLocation(world,getItem().copyWithCount(1));discard();}
    @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);out.putDouble("BolaDistance",distance);out.putBoolean("BolaCreative",creative);out.putBoolean("BolaTransferred",transferred);}
    @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);distance=Math.max(0,in.getDoubleOr("BolaDistance",0));creative=in.getBooleanOr("BolaCreative",false);transferred=in.getBooleanOr("BolaTransferred",false);}
}
