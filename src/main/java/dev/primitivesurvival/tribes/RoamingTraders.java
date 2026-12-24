package dev.primitivesurvival.tribes;
import dev.primitivesurvival.combat.WeaponMeleeGoal;

import com.mojang.serialization.Codec;
import dev.primitivesurvival.*;
import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.metallurgy.Minerals;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;

/** Keep native trader UUID, roaming/despawn and llama ownership; provision finite possessions once. */
public final class RoamingTraders {
    public static final AttachmentType<AppearanceProfile> LOOK=AttachmentRegistry.create(Identifier.parse("primitive_survival:roaming_appearance"),b->b.persistent(AppearanceProfile.CODEC).syncWith(AppearanceProfile.STREAM,AttachmentSyncPredicate.all()));
    public static final AttachmentType<String> CULTURE=AttachmentRegistry.create(Identifier.parse("primitive_survival:roaming_culture"),b->b.persistent(Codec.STRING).syncWith(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8,AttachmentSyncPredicate.all()));
    public static final List<String> RARE=List.of("minecraft:diamond","minecraft:emerald","minecraft:saddle","primitive_survival:iron_knife","primitive_survival:horn_bow","primitive_survival:bronze_longsword","primitive_survival:iron_longsword");
    public static void initialize(){
        TraderCompanions.initialize();
        var s=TribeData.get().neanderthal();
        FabricDefaultAttributeRegistry.register(EntityTypes.WANDERING_TRADER,Mob.createMobAttributes().add(Attributes.MAX_HEALTH,s.health()).add(Attributes.ATTACK_DAMAGE,s.damage()).add(Attributes.ATTACK_SPEED,4).add(Attributes.MOVEMENT_SPEED,TribeData.get().human().speed()).add(Attributes.KNOCKBACK_RESISTANCE,s.resistance()).add(Attributes.FOLLOW_RANGE,TribeData.get().chase()));
        ServerEntityEvents.ENTITY_LOAD.register((e,w)->{if(e instanceof RoamingTraderAccess trader){trader.roaming().prepare();TraderCompanions.resume((WanderingTrader)e);}});
    }
    public static void goals(WanderingTrader trader,GoalSelector goals,GoalSelector targets){
        // Native free invisibility/milk and fleeing replace the user's finite combat potion/metal fighting.
        goals.getAvailableGoals().removeIf(g->g.getGoal() instanceof UseItemGoal||g.getGoal() instanceof AvoidEntityGoal||g.getGoal() instanceof PanicGoal);
        goals.addGoal(0,new Goal(){
            {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
            private State state(){return ((RoamingTraderAccess)trader).roaming();}
            @Override public boolean canUse(){return trader.isAlive()&&(state().drinkRequested&&!state().potion.isEmpty()||trader.getOffhandItem().is(BrewingItems.ULTIMATE));}
            @Override public boolean canContinueToUse(){return trader.isAlive()&&trader.isUsingItem()&&trader.getUseItem().is(BrewingItems.ULTIMATE);}
            @Override public void start(){var s=state();trader.getNavigation().stop();s.nightLight.suspend();if(!trader.getOffhandItem().isEmpty()&&!trader.getOffhandItem().is(BrewingItems.ULTIMATE)){var previous=trader.getOffhandItem();dev.primitivesurvival.storage.MaterialPouch.insert(s.stock(),previous);if(!previous.isEmpty()&&trader.level() instanceof ServerLevel w)trader.spawnAtLocation(w,previous);trader.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);}if(!trader.getOffhandItem().is(BrewingItems.ULTIMATE)){trader.setItemSlot(EquipmentSlot.OFFHAND,s.potion);s.potion=ItemStack.EMPTY;}s.drinkRequested=false;trader.startUsingItem(InteractionHand.OFF_HAND);}
            @Override public void tick(){trader.getNavigation().stop();}
            @Override public void stop(){trader.stopUsingItem();var off=trader.getOffhandItem();if(off.is(BrewingItems.ULTIMATE)){state().potion=off;}else if(!off.isEmpty()){var moving=off.copy();dev.primitivesurvival.storage.MaterialPouch.insert(state().stock(),moving);if(!moving.isEmpty()&&trader.level() instanceof ServerLevel w)trader.spawnAtLocation(w,moving);}trader.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);}
        });
        goals.addGoal(1,new WeaponMeleeGoal(trader,1.4){
            @Override public boolean canContinueToUse(){var target=trader.getTarget();return target!=null&&target.isAlive()&&trader.distanceToSqr(target)<=TribeData.get().chase()*TribeData.get().chase()&&!(target instanceof Player p&&(p.isSpectator()||p.hasInfiniteMaterials()));}
        });
        targets.addGoal(1,new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(trader));
    }
    public static final class State {
        private final WanderingTrader npc;
        public final NpcNightLight nightLight;
        private final SimpleContainer stock=new SimpleContainer(18);
        private final Set<UUID> hostile=new HashSet<>();
        private final Map<UUID,java.lang.ref.WeakReference<Mob>> threats=new HashMap<>();
        private ItemStack potion=ItemStack.EMPTY;
        private boolean ready,drinkRequested,companionsPending,spawnProfilePending,weaponChecked;
        private UUID customer;
        private TribeData.Stats applied;
        private double appliedSpeed=Double.NaN;
        public State(WanderingTrader npc){this.npc=npc;nightLight=new NpcNightLight(npc);}
        public void newSpawn(EntitySpawnReason reason){companionsPending=true;spawnProfilePending=reason!=EntitySpawnReason.EVENT;}
        public boolean companionsPending(){return companionsPending;}
        public boolean spawnProfilePending(){return spawnProfilePending;}
        public void spawnProfileApplied(){spawnProfilePending=false;}
        public void companionsComplete(){companionsPending=false;}
        public String culture(){return npc.getAttachedOrElse(CULTURE,"woodland");}
        public SimpleContainer stock(){prepare();return stock;}
        public ItemStack reserve(){prepare();return potion;}
        public void prepare(){
            if(npc.level().isClientSide()||!npc.isAlive()||npc.isRemoved())return;
            var masking=dev.primitivesurvival.entities.ScentMasking.EFFECT;if(!npc.hasEffect(masking)||npc.getEffect(masking).getDuration()!=-1)npc.forceAddEffect(new net.minecraft.world.effect.MobEffectInstance(masking,-1,0,false,false,true),npc);
            var s=TribeData.get().neanderthal();double speed=TribeData.get().human().speed();if(!s.equals(applied)||speed!=appliedSpeed){double ratio=npc.getHealth()/Math.max(1,npc.getMaxHealth());npc.getAttribute(Attributes.MAX_HEALTH).setBaseValue(s.health());npc.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(s.damage());npc.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);npc.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(s.resistance());npc.setHealth((float)(npc.getMaxHealth()*ratio));applied=s;appliedSpeed=speed;}
            if(ready){
                // Old native drinking could erase a previously provisioned hand. Repair that save once.
                if(!weaponChecked&&canEquip()){weaponChecked=true;if(npc.getMainHandItem().isEmpty()&&!equipFromStock())npc.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_KNIFE));}
                equipFromStock();
                return;
            }ready=true;weaponChecked=true;
            var r=new Random(npc.getUUID().getMostSignificantBits()^npc.getUUID().getLeastSignificantBits());
            if(!npc.hasAttached(LOOK))npc.setAttached(LOOK,AppearanceCatalog.random(r));
            if(!npc.hasAttached(CULTURE))npc.setAttached(CULTURE,List.of("woodland","river","steppe","arid").get(r.nextInt(4)));
            stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,12+r.nextInt(53)));int slot=1;
            for(var offer:TribeData.culture(culture()).offers()){if(slot>=11)break;if(!TribeLoadouts.allowedAtSpawn(offer.item())||RARE.contains(offer.item())||offer.item().equals("minecraft:wheat")||offer.item().equals("minecraft:carrot"))continue;var item=BuiltInRegistries.ITEM.getValue(Identifier.parse(offer.item()));stock.setItem(slot++,new ItemStack(item,Math.min(item.getDefaultMaxStackSize(),Math.max(1,offer.count()*(1+r.nextInt(2))))));}
            var rare=new ArrayList<>(RARE);rare.removeIf(id->!TribeLoadouts.allowedAtSpawn(id));Collections.shuffle(rare,r);int count=2+r.nextInt(3);for(int i=0;i<count;i++)stock.setItem(slot++,new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(rare.get(i)))));
            var weapons=TribeLoadouts.startingWeapons();
            if(!npc.getMainHandItem().isEmpty())dev.primitivesurvival.storage.MaterialPouch.insert(stock,npc.getMainHandItem().copy());
            npc.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(weapons.get(r.nextInt(weapons.size()))));
            potion=new ItemStack(BrewingItems.ULTIMATE);potion.set(ModComponents.HERBAL_DOSE,BrewingData.dose(BrewingData.ultimateHerbs(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(npc.level()))));
            String metal=TribeLoadouts.roll(npc.getUUID()).armorMetal();
            for(var armorSlot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST))if(npc.getItemBySlot(armorSlot).isEmpty())npc.setItemSlot(armorSlot,new ItemStack(TribeLoadouts.armor(metal,armorSlot==EquipmentSlot.HEAD)));
            equipFromStock();
        }
        public boolean allowed(Player p){prepare();return npc.isAlive()&&!npc.isRemoved()&&!npc.isBaby()&&npc.getTarget()==null&&!npc.isUsingItem()&&!hostile.contains(p.getUUID());}
        public boolean acquire(UUID id){if(customer!=null&&!customer.equals(id))return false;customer=id;npc.getNavigation().stop();return true;}
        public void release(UUID id){if(id.equals(customer)){customer=null;npc.setTradingPlayer(null);}}
        private boolean canEquip(){return npc.isAlive()&&!npc.isRemoved()&&customer==null&&npc.getTradingPlayer()==null&&!npc.isUsingItem();}
        private static float meleeDamage(ItemStack item){
            if(item.isEmpty()||item.getItem() instanceof ProjectileWeaponItem||item.getItem() instanceof dev.primitivesurvival.combat.JavelinItem)return 0;
            if(!item.has(net.minecraft.core.component.DataComponents.WEAPON)&&!item.has(net.minecraft.core.component.DataComponents.KINETIC_WEAPON))return 0;
            int max=ToolWear.maximum(item);if(max>0&&ToolWear.damage(item)>=max)return 0;
            float damage=CombatRules.damage(item);return Float.isFinite(damage)&&damage>1?damage:0;
        }
        /** Compare actual stack attributes, retaining the held weapon on ties. Never touch trade escrow. */
        private boolean equipFromStock(){
            if(!canEquip())return false;
            Container[] bags={stock,npc.getInventory()};int size=stock.getContainerSize()+npc.getInventory().getContainerSize();
            var held=npc.getMainHandItem();float best=meleeDamage(held);ItemStack chosen=ItemStack.EMPTY;SimpleContainer replacement=null;
            for(int i=0;i<size;i++){
                var candidate=i<18?stock.getItem(i):npc.getInventory().getItem(i-18);float damage=meleeDamage(candidate);if(damage<=best)continue;
                // Simulate removal and stowage first, including a full bag and stacked stone tools.
                var copy=new SimpleContainer(size);int at=0;for(var bag:bags)for(int j=0;j<bag.getContainerSize();j++)copy.setItem(at++,bag.getItem(j).copy());
                var weapon=copy.removeItem(i,1);var previous=held.copy();dev.primitivesurvival.storage.MaterialPouch.insert(copy,previous);if(!previous.isEmpty())continue;
                best=damage;chosen=weapon;replacement=copy;
            }
            if(replacement==null)return false;
            int at=0;for(var bag:bags){for(int j=0;j<bag.getContainerSize();j++)bag.setItem(j,replacement.getItem(at++));bag.setChanged();}
            npc.setItemSlot(EquipmentSlot.MAINHAND,chosen);return true;
        }
        private boolean validThreat(Mob attacker){return attacker!=npc&&attacker.isAlive()&&!attacker.isRemoved()&&attacker.level()==npc.level()&&attacker.getTarget()==npc&&!npc.isAlliedTo(attacker);}
        public void targetedBy(Mob attacker){if(!npc.isAlive()||npc.isRemoved()||!validThreat(attacker))return;var previous=threats.get(attacker.getUUID());if(previous!=null&&previous.get()==attacker)return;threats.put(attacker.getUUID(),new java.lang.ref.WeakReference<>(attacker));prepare();if((npc.getTarget()==null||!npc.getTarget().isAlive())&&npc.distanceToSqr(attacker)<=TribeData.get().chase()*TribeData.get().chase())offend(attacker);}
        /** Only revisit already announced targets; never scan all nearby mobs each tick. */
        public void updateThreats(){if(threats.isEmpty()||npc.tickCount%5!=0)return;threats.values().removeIf(ref->{var enemy=ref.get();return enemy==null||!validThreat(enemy);});var target=npc.getTarget();if(target!=null&&target.isAlive()&&target.level()==npc.level()&&npc.distanceToSqr(target)<=TribeData.get().chase()*TribeData.get().chase())return;if(target!=null)npc.setTarget(null);threats.values().stream().map(java.lang.ref.WeakReference::get).filter(Objects::nonNull).filter(enemy->npc.distanceToSqr(enemy)<=TribeData.get().chase()*TribeData.get().chase()).min(Comparator.comparingDouble((Mob enemy)->npc.distanceToSqr(enemy)).thenComparingInt(Entity::getId)).ifPresent(this::offend);}
        public void offend(LivingEntity attacker){if(attacker instanceof Player p)hostile.add(p.getUUID());TraderCompanions.releaseForCombat(npc);if(npc.getTarget()!=attacker)npc.setTarget(attacker);if(npc.getTradingPlayer() instanceof ServerPlayer p)p.closeContainer();npc.setTradingPlayer(null);customer=null;equipFromStock();}
        public void hit(LivingEntity attacker){prepare();drinkRequested=!potion.isEmpty();if(attacker!=null&&attacker!=npc&&!(attacker instanceof Player p&&(p.isSpectator()||p.hasInfiniteMaterials())))offend(attacker);}
        public void save(ValueOutput out){prepare();nightLight.save(out);out.putBoolean("PrimitiveRoamingWeaponChecked",weaponChecked);out.putBoolean("PrimitiveRoamingReady",ready);out.putBoolean("PrimitiveRoamingCompanionsPending",companionsPending);out.putBoolean("PrimitiveRoamingSpawnProfilePending",spawnProfilePending);out.store("PrimitiveRoamingStock",ItemStack.OPTIONAL_CODEC.listOf(),java.util.stream.IntStream.range(0,18).mapToObj(stock::getItem).toList());out.store("PrimitiveRoamingPotion",ItemStack.OPTIONAL_CODEC,potion);out.putBoolean("PrimitiveRoamingDrink",drinkRequested);out.store("PrimitiveRoamingHostile",Codec.STRING.listOf(),hostile.stream().map(UUID::toString).toList());}
        public void load(ValueInput in){nightLight.load(in);weaponChecked=in.getBooleanOr("PrimitiveRoamingWeaponChecked",false);ready=in.getBooleanOr("PrimitiveRoamingReady",false);companionsPending=in.getBooleanOr("PrimitiveRoamingCompanionsPending",false);spawnProfilePending=in.getBooleanOr("PrimitiveRoamingSpawnProfilePending",false);var items=in.read("PrimitiveRoamingStock",ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());for(int i=0;i<18;i++)stock.setItem(i,i<items.size()?items.get(i):ItemStack.EMPTY);potion=in.read("PrimitiveRoamingPotion",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);drinkRequested=in.getBooleanOr("PrimitiveRoamingDrink",false);hostile.clear();for(var id:in.read("PrimitiveRoamingHostile",Codec.STRING.listOf()).orElse(List.of()))try{hostile.add(UUID.fromString(id));}catch(IllegalArgumentException ignored){}applied=null;}
        public void drop(ServerLevel world){nightLight.drain();for(var p:world.getServer().getPlayerList().getPlayers())if(p.containerMenu instanceof TradeMenu menu&&menu.holds((RoamingTraderAccess)npc))p.closeContainer();dev.primitivesurvival.carcass.Carcasses.create(world,npc,stock,potion);potion=ItemStack.EMPTY;}
    }
}
