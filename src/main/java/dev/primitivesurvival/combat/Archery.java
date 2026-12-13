package dev.primitivesurvival.combat;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class Archery {
    public static Item LONGBOW,HORN_BOW,ARROW,POISON_ARROW,HORN;
    public static EntityType<StoneArrow> TYPE;
    private static Identifier id(String n){return Identifier.parse("primitive_survival:"+n);}
    private static Item.Properties props(String n){return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id(n)));}
    public static void initialize(){
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,id("stone_arrow"),EntityType.Builder.<StoneArrow>of(StoneArrow::new,MobCategory.MISC).sized(.5F,.5F).clientTrackingRange(4).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE,id("stone_arrow"))));
        LONGBOW=Registry.register(BuiltInRegistries.ITEM,id("longbow"),new PrimitiveBow(props("longbow").durability(384)));
        HORN_BOW=Registry.register(BuiltInRegistries.ITEM,id("horn_bow"),new PrimitiveBow(props("horn_bow").durability(512)));
        ARROW=registerArrow("stone_arrow");
        POISON_ARROW=registerArrow("poison_arrow");
        HORN=Registry.register(BuiltInRegistries.ITEM,id("aurochs_horn"),new Item(props("aurochs_horn")));
    }
    private static Item registerArrow(String name) {
        return Registry.register(BuiltInRegistries.ITEM,id(name),new ArrowItem(props(name)){
            @Override public AbstractArrow createArrow(Level w,ItemStack s,LivingEntity owner,ItemStack bow){return new StoneArrow(w,owner,s,bow);}
            @Override public Projectile asProjectile(Level w,Position p,ItemStack s,Direction d){var a=new StoneArrow(w,p.x(),p.y(),p.z(),s);a.pickup=AbstractArrow.Pickup.ALLOWED;return a;}
        });
    }
    public static void damage(AbstractArrow arrow,ItemStack weapon){if(weapon.is(HORN_BOW))arrow.setBaseDamage(((dev.primitivesurvival.mixin.ArrowDamageAccess)arrow).primitive$damage()*1.35);}
    public static double amplitude(ItemStack bow,double ticks){double onset=bow.is(HORN_BOW)?50:100,growth=bow.is(HORN_BOW)?90:160;return Math.max(0,Math.min(1,(ticks-onset)/growth))*(bow.is(HORN_BOW)?3.2:2.4);}
    public static double yaw(ItemStack bow,double ticks){return amplitude(bow,ticks)*(Math.sin(ticks*.17)*.7+Math.sin(ticks*.071+1)*.3);}
    public static double pitch(ItemStack bow,double ticks){return amplitude(bow,ticks)*(.55*Math.sin(ticks*.137+.7)+.2*Math.sin(ticks*.047));}
    public static final class PrimitiveBow extends BowItem {
        PrimitiveBow(Item.Properties p){super(p);}
        @Override protected void shoot(ServerLevel level,LivingEntity shooter,InteractionHand hand,ItemStack weapon,java.util.List<ItemStack> projectiles,float power,float uncertainty,boolean crit,LivingEntity target){super.shoot(level,shooter,hand,weapon,projectiles,power*(4.0F/3.0F),uncertainty,crit,target);}
        @Override protected Projectile createProjectile(Level w,LivingEntity shooter,ItemStack weapon,ItemStack ammunition,boolean crit){var arrow=super.createProjectile(w,shooter,weapon,ammunition,crit);if(arrow instanceof AbstractArrow a)damage(a,weapon);return arrow;}
    }
    public static final class StoneArrow extends AbstractArrow implements ItemSupplier {
        private static final EntityDataAccessor<Boolean> POISONED = SynchedEntityData.defineId(StoneArrow.class, EntityDataSerializers.BOOLEAN);

        public StoneArrow(EntityType<? extends StoneArrow> type,Level w){super(type,w);}
        public StoneArrow(Level w,LivingEntity owner,ItemStack item,ItemStack bow){super(TYPE,owner,w,item.copyWithCount(1),bow);entityData.set(POISONED,item.is(POISON_ARROW));}
        public StoneArrow(Level w,double x,double y,double z,ItemStack item){super(TYPE,x,y,z,w,item.copyWithCount(1),null);entityData.set(POISONED,item.is(POISON_ARROW));}

        @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(POISONED, false);
        }

        @Override protected void setPickupItemStack(ItemStack stack) {
            super.setPickupItemStack(stack);
            entityData.set(POISONED, getPickupItemStackOrigin().is(POISON_ARROW));
        }

        @Override protected void doPostHurtEffects(LivingEntity target) {
            super.doPostHurtEffects(target);
            if (entityData.get(POISONED)) target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), getEffectSource());
        }

        @Override protected ItemStack getPickupItem() {
            var stack = super.getPickupItem();
            return stack.is(POISON_ARROW) ? stack.transmuteCopy(ARROW) : stack;
        }

        @Override protected ItemStack getDefaultPickupItem(){return new ItemStack(ARROW);}
        @Override public ItemStack getItem(){return new ItemStack(entityData.get(POISONED) ? POISON_ARROW : ARROW);}
    }
}
