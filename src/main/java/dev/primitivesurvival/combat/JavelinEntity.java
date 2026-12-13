package dev.primitivesurvival.combat;

import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassProjectile;
import dev.primitivesurvival.carcass.ProjectileImpact;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

public final class JavelinEntity extends AbstractArrow implements ItemSupplier {
    private static final EntityDataAccessor<ItemStack> VISUAL=SynchedEntityData.defineId(JavelinEntity.class,EntityDataSerializers.ITEM_STACK);
    private boolean dealtDamage;
    private int chargeTicks=JavelinItem.FULL_CHARGE_TICKS;
    public JavelinEntity(EntityType<? extends JavelinEntity> type,Level level){super(type,level);}
    public JavelinEntity(Level level,LivingEntity owner,ItemStack spear){
        this(level,owner,spear,JavelinItem.FULL_CHARGE_TICKS);
    }
    public JavelinEntity(Level level,LivingEntity owner,ItemStack spear,int chargeTicks){
        super(Javelins.TYPE,owner,level,spear,spear);entityData.set(VISUAL,spear.copyWithCount(1));pickup=Pickup.ALLOWED;
        this.chargeTicks=Math.clamp(chargeTicks,CombatBalance.MIN_THROW_TICKS,JavelinItem.FULL_CHARGE_TICKS);
    }
    public int chargeTicks(){return chargeTicks;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(VISUAL,ItemStack.EMPTY);}
    @Override public ItemStack getItem(){return entityData.get(VISUAL);}
    public boolean lodged(){return isInGround();}
    @Override protected ItemStack getDefaultPickupItem(){return new ItemStack(Items.WOODEN_SPEAR);}
    @Override public ItemStack getWeaponItem(){return getPickupItemStackOrigin();}
    @Override protected Collection<EntityHitResult> findHitEntities(Vec3 from,Vec3 to){return dealtDamage?List.of():super.findHitEntities(from,to);}
    @Override protected void onHitEntity(EntityHitResult hit){
        if(!(level() instanceof ServerLevel world)||dealtDamage)return;
        dealtDamage=true;
        if(hit.getEntity() instanceof CarcassEntity body){
            ((CarcassProjectile)(AbstractArrow)this).primitive$embed(body,ProjectileImpact.capture(body,hit.getLocation(),getDeltaMovement()));
            playSound(SoundEvents.TRIDENT_HIT,1,1);
            return;
        }
        float damage=JavelinItem.payloadImpactDamage(getWeaponItem(),chargeTicks);
        var source=damageSources().trident(this,getOwner()==null?this:getOwner());
        var impact=hit.getEntity() instanceof LivingEntity living?ProjectileImpact.capture(living,hit.getLocation(),getDeltaMovement()):null;
        boolean hurt=hit.getEntity().hurtServer(world,source,damage);
        if(hurt&&impact!=null&&hit.getEntity() instanceof LivingEntity living){
            if(CombatBalance.obsidian(getWeaponItem())&&CombatBalance.wearCoverage(getWeaponItem(),living)>0)extraImpactWear(world);
            doKnockback(living,source);doPostHurtEffects(living);
            ((CarcassProjectile)(AbstractArrow)this).primitive$embed(living,impact);
            playSound(SoundEvents.TRIDENT_HIT,1,1);
            return;
        }
        setDeltaMovement(getDeltaMovement().scale(-.01).add(0,.05,0));playSound(SoundEvents.TRIDENT_HIT,1,1);
    }
    private void extraImpactWear(ServerLevel world){
        if(getOwner() instanceof Player p&&p.hasInfiniteMaterials())return;
        var spear=getWeaponItem();int jab=spear.getOrDefault(DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1)).itemDamagePerAttack();
        int units=jab*3+spear.getOrDefault(dev.primitivesurvival.ModComponents.JAVELIN_HALF_WEAR,0);int wear=units/2;
        if(getOwner() instanceof net.minecraft.server.level.ServerPlayer p)spear.hurtWithoutBreaking(wear,p);
        else spear.hurtAndBreak(Math.min(wear,Math.max(0,spear.getMaxDamage()-spear.getDamageValue()-1)),world,null,ignored->{});
        spear.set(dev.primitivesurvival.ModComponents.JAVELIN_HALF_WEAR,units%2);entityData.set(VISUAL,spear.copy());
    }
    @Override protected boolean tryPickup(Player player){return pickup==Pickup.ALLOWED&&Javelins.recover(player,getPickupItem())||super.tryPickup(player);}
    @Override public void playerTouch(Player player){if(!isRemoved())super.playerTouch(player);}
    @Override protected void tickDespawn(){} // A lodged reusable spear remains until physically recovered.
    @Override protected void addAdditionalSaveData(ValueOutput output){super.addAdditionalSaveData(output);output.putBoolean("JavelinHit",dealtDamage);output.putInt("JavelinChargeTicks",chargeTicks);}
    @Override protected void readAdditionalSaveData(ValueInput input){super.readAdditionalSaveData(input);dealtDamage=input.getBooleanOr("JavelinHit",false);chargeTicks=Math.clamp(input.getIntOr("JavelinChargeTicks",JavelinItem.FULL_CHARGE_TICKS),CombatBalance.MIN_THROW_TICKS,JavelinItem.FULL_CHARGE_TICKS);entityData.set(VISUAL,getPickupItemStackOrigin().copy());}
}
