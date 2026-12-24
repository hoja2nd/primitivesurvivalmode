package dev.primitivesurvival.tribes;

import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;

/** Local, bounded decisions over loaded entities and real containers. No remote war/economy ticker. */
public final class CampLife {
    private static final Map<ServerLevel,Map<UUID,CampStandard.Marker>> LOADED=new IdentityHashMap<>();
    private static final ThreadLocal<Set<UUID>> ALERTED=new ThreadLocal<>();
    private static final Map<ServerLevel,Rosters> ROSTERS=new IdentityHashMap<>();
    private static final class Rosters {long tick=Long.MIN_VALUE;final Map<UUID,List<TribeNpc>> camps=new HashMap<>();}
    public static void invalidateRoster(ServerLevel world,UUID id){var r=ROSTERS.get(world);if(r!=null)r.camps.remove(id);}
    public static void initialize(){CampLampCare.initialize();CampWaterCare.initialize();NpcNightRest.initialize();PenExitQueue.initialize();ServerTickEvents.END_LEVEL_TICK.register(CampLife::tick);ServerLifecycleEvents.SERVER_STOPPED.register(s->{LOADED.clear();ROSTERS.clear();});}
    public static void loaded(ServerLevel w,CampStandard.Marker m){if(m.id!=null&&CampLedger.get(w).inDimension(m.id,w)&&m.sites.version()>0)LOADED.computeIfAbsent(w,k->new LinkedHashMap<>()).putIfAbsent(m.id,m);}
    public static void unloaded(ServerLevel w,CampStandard.Marker m){var camps=LOADED.get(w);if(camps!=null&&m.id!=null)camps.remove(m.id,m);}
    public static boolean active(ServerLevel w,UUID id){var map=LOADED.get(w);var c=CampLedger.get(w).get(id);return map!=null&&map.containsKey(id)&&c!=null&&!c.destroyed()&&w.hasNearbyAlivePlayer(c.home().getX(),c.home().getY(),c.home().getZ(),TribeData.get().sleep());}
    public static List<Container> stores(ServerLevel w,CampLedger.Camp camp){
        var result=new ArrayList<Container>();if(camp==null)return result;
        for(var p:camp.sites().places().getOrDefault("stock",List.of()))if(w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null&&w.getBlockEntity(p) instanceof Container c)result.add(c);
        return result;
    }
    public static List<TribeNpc> residents(ServerLevel w,UUID id){var c=CampLedger.get(w).get(id);if(c==null||!CampLedger.get(w).inDimension(id,w))return List.of();var r=ROSTERS.computeIfAbsent(w,k->new Rosters());if(r.tick!=w.getGameTime()){r.tick=w.getGameTime();r.camps.clear();}return r.camps.computeIfAbsent(id,k->w.getEntitiesOfClass(TribeNpc.class,new AABB(c.home()).inflate(96),n->n.isAlive()&&!n.hired()&&n.campId().equals(id)).stream().limit(16).toList()).stream().filter(n->n.isAlive()&&!n.hired()).toList();}
    /** Compatibility bridge: tribes no longer feed livestock. */
    public static boolean feed(TribeNpc npc,Animal animal){return false;}
    public static int deposit(TribeNpc npc){
        int moved=0;var world=(ServerLevel)npc.level();
        var camp=CampLedger.get(world).get(npc.campId());
        for(int i=0;i<npc.cargo.getContainerSize();i++){var item=npc.cargo.getItem(i);int count=item.getCount();
            var positions=camp==null?List.<BlockPos>of():camp.sites().places().getOrDefault("stock_"+CampSupplies.category(item.getItem()),camp.sites().places().containsKey("stock_materials")?List.of():camp.sites().places().getOrDefault("stock",List.of()));
            for(var at:positions)if(world.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)!=null&&world.getBlockEntity(at) instanceof Container c&&MaterialPouch.insert(c,item))break;
            moved+=count-item.getCount();if(item.isEmpty())npc.cargo.setItem(i,ItemStack.EMPTY);
        }npc.cargo.setChanged();return moved;
    }
    public static void alert(TribeNpc victim,LivingEntity attacker){
        if(!(victim.level() instanceof ServerLevel world)||!victim.validTarget(attacker))return;
        var camp=CampLedger.get(world).get(victim.campId());if(camp==null)return;
        boolean root=ALERTED.get()==null;if(root)ALERTED.set(new HashSet<>());
        try{if(!ALERTED.get().add(victim.campId()))return;
            for(var ally:residents(world,victim.campId()))if(ally.validTarget(attacker)&&ally.distanceToSqr(attacker)<=TribeData.get().combatChase()*TribeData.get().combatChase()){
                ally.huntVictim=null;ally.behavior="defend";ally.destination=null;if(ally.getTarget()!=attacker)ally.setTarget(attacker);
            }
        }finally{if(root)ALERTED.remove();}
    }
    private static BlockPos shelter(TribeNpc npc,LivingEntity threat){var c=CampLedger.get((ServerLevel)npc.level()).get(npc.campId());return c==null?npc.getHomePosition():c.sites().places().getOrDefault("rest",List.of(c.home())).stream().max(Comparator.comparingDouble(p->p.distToCenterSqr(threat.position()))).orElse(c.home());}
    private static boolean enemy(TribeNpc npc,LivingEntity other){
        if(!npc.validTarget(other))return false;
        if(other instanceof net.minecraft.world.entity.player.Player p)return npc.hostile(p);
        if(other instanceof TribeNpc t){
            if(t.hired()&&t.getTarget() instanceof TribeNpc target&&!target.hired()&&npc.campId().equals(target.campId()))return true;
            return npc.barbarian()!=t.barbarian();
        }
        if(npc.barbarian()&&other instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader)return true;
        if(other instanceof Mob m){var b=AnimalBrain.get(m);var focus=m.getTarget()!=null?m.getTarget():b!=null&&(b.state()==AnimalBrain.State.ATTACK||b.state()==AnimalBrain.State.HUNT)?b.focus():null;return focus==npc||focus instanceof TribeNpc n&&n.campId().equals(npc.campId())||focus!=null&&npc.campId().equals(CampLivestock.owner(focus));}
        return false;
    }
    private static boolean edibleTarget(TribeNpc npc,Animal animal){
        if(!npc.validTarget(animal)||animal.isBaby())return false;var own=CampLivestock.owner(animal);
        if(own!=null)return false;
        if(animal instanceof OwnableEntity pet&&pet.getOwnerReference()!=null)return false;
        var p=AnimalAIConfig.get(AnimalBrain.id(animal));return p!=null&&p.has("prey")&&!p.has("predator");
    }
    public static void update(TribeNpc npc,ServerLevel world){
        if(npc.getVehicle() instanceof Animal)npc.stopRiding();
        var camp=CampLedger.get(world).get(npc.campId());if(camp==null||!CampLedger.get(world).inDimension(npc.campId(),world))return;long now=world.getGameTime();
        var exit=((PenNavigation)npc.getNavigation()).exit();if(exit!=null){npc.destination=exit;npc.behavior="leave_pen";return;}if(npc.behavior.equals("leave_pen")){npc.destination=null;npc.behavior="idle";npc.nextWork=0;}
        if(npc.getTarget()==null&&CampProperty.warningTarget(npc)!=null){npc.behavior="warn";return;}
        var target=npc.getTarget();if(target!=null)npc.returningFromCombat=false;double leash=camp.sites().radius()+32;
        if(target!=null&&(!npc.canPursue(target)||target.getUUID().equals(npc.huntVictim)&&npc.raidTarget==null&&camp.home().distToCenterSqr(target.position())>leash*leash)){boolean combat=!target.getUUID().equals(npc.huntVictim);npc.setTarget(null);npc.getNavigation().stop();npc.getMoveControl().setWait();if(target.isAlive()||!target.getUUID().equals(npc.huntVictim)){npc.huntVictim=null;npc.huntAfter=now+CampRules.get().huntRest();}target=null;npc.destination=camp.home();npc.behavior="return";if(combat)npc.beginCombatReturn();npc.nextWork=now+CampRules.get().scan();}
        if(npc.trading()&&target==null){npc.getNavigation().stop();npc.behavior="trade";return;}
        if(now<npc.nextWork)return;npc.nextWork=now+CampRules.get().scan();
        var nearby=world.getEntitiesOfClass(LivingEntity.class,npc.getBoundingBox().inflate(32),e->npc.validTarget(e)&&npc.distanceToSqr(e)<=32*32);
        var threat=nearby.stream().filter(e->enemy(npc,e)&&npc.getSensing().hasLineOfSight(e)).min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
        if(threat!=null){
            alert(npc,threat);return;
        }
        if(npc.getTarget()!=null){npc.behavior=npc.huntVictim!=null?"hunt":"attack";return;}
        if(npc.returningFromCombat){npc.destination=camp.home();npc.behavior="return";if(camp.home().distToCenterSqr(npc.position())>9)return;npc.returningFromCombat=false;}
        if(npc.retreating){returnHome(npc,camp);return;}
        if(npc.raidTarget!=null){raidMove(npc,world,camp);return;}
        if(npc.huntVictim!=null&&butcher(npc,world))return;
        if(npc.nightRest.update(world,camp))return;
        if(CampWaterCare.work(npc,world,camp))return;
        if(CampLampCare.work(npc,world,camp))return;
        if(!npc.cargo.isEmpty()){returnHome(npc,camp);return;}
        if(npc.pale()&&npc.villageRoutine.day(world,camp))return;
        if(npc.hunter()&&now>=npc.huntAfter&&!camp.destroyed()){
            var animal=nearby.stream().filter(e->e instanceof Animal a&&edibleTarget(npc,a)&&npc.getSensing().hasLineOfSight(e)).min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
            if(animal!=null&&residents(world,npc.campId()).stream().filter(n->n.getTarget()!=null).count()<CampRules.get().combatants()){npc.huntVictim=animal.getUUID();npc.setTarget(animal);npc.behavior="hunt";return;}
        }
        if(npc.behavior.equals("herd")){npc.destination=null;npc.nextActivity=0;npc.getNavigation().stop();}
        if(now>=npc.nextActivity||npc.destination==null){
            npc.nextActivity=now+CampRules.get().activity()+npc.getRandom().nextInt(160);
            String use=npc.job().equals("merchant")?"trade":npc.job().equals("craftsman")?"workshop":npc.guard()?"trade":List.of("fire","workshop","warehouse","rest").get(npc.getRandom().nextInt(4));
            var choices=camp.sites().places().getOrDefault(use,List.of(camp.home()));npc.destination=choices.get(npc.getRandom().nextInt(choices.size()));
            if(npc.guard()){var patrol=camp.sites().places().getOrDefault("patrol",List.of(camp.home()));npc.destination=patrol.get(npc.getRandom().nextInt(patrol.size()));}
            npc.behavior=use;eat(npc,world,camp);
        }
    }
    private static void returnHome(TribeNpc npc,CampLedger.Camp camp){
        npc.destination=camp.sites().first("warehouse",camp.home());npc.behavior="return";
        if(npc.destination.distToCenterSqr(npc.position())<9){deposit(npc);if(npc.cargo.isEmpty()){npc.raidTarget=null;npc.retreating=false;npc.huntAfter=npc.level().getGameTime()+CampRules.get().huntRest();}}
    }
    private static boolean butcher(TribeNpc npc,ServerLevel world){
        var victim=world.getEntity(npc.huntVictim);if(victim instanceof LivingEntity living&&living.isAlive()){if(npc.distanceToSqr(living)<48*48){npc.setTarget(living);return true;}npc.huntVictim=null;return false;}
        var corpse=world.getEntitiesOfClass(CarcassEntity.class,npc.getBoundingBox().inflate(32),c->npc.huntVictim.equals(c.source())).stream().min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
        if(corpse==null){npc.huntVictim=null;npc.huntAfter=world.getGameTime()+CampRules.get().huntRest();return false;}
        npc.destination=corpse.blockPosition();npc.behavior="butcher";if(npc.distanceToSqr(corpse)>9)return true;
        var knife=java.util.stream.Stream.concat(java.util.stream.Stream.of(npc.getOffhandItem(),npc.getMainHandItem()),java.util.stream.IntStream.range(0,npc.stock().getContainerSize()).mapToObj(i->npc.stock().getItem(i))).filter(s->dev.primitivesurvival.crafting.ToolFunctions.of(s).contains("knife")&&dev.primitivesurvival.ToolWear.damage(s)<dev.primitivesurvival.ToolWear.maximum(s)).findFirst().orElse(ItemStack.EMPTY);if(knife.isEmpty()){npc.huntVictim=null;return false;}
        for(int i=0;i<corpse.getContainerSize();i++)if(!corpse.getItem(i).isEmpty()){
            var copy=new SimpleContainer(java.util.stream.IntStream.range(0,npc.cargo.getContainerSize()).mapToObj(s->npc.cargo.getItem(s).copy()).toArray(ItemStack[]::new));
            if(!MaterialPouch.insert(copy,corpse.getItem(i).copy())){npc.huntVictim=null;return false;}
            for(int s=0;s<copy.getContainerSize();s++)npc.cargo.setItem(s,copy.getItem(s));corpse.removeItemNoUpdate(i);if(knife==npc.getOffhandItem())knife.hurtAndBreak(1,npc,EquipmentSlot.OFFHAND);else if(knife==npc.getMainHandItem())knife.hurtAndBreak(1,npc,EquipmentSlot.MAINHAND);else{knife.hurtAndBreak(1,world,null,ignored->{});npc.stock().setChanged();}npc.swing(knife==npc.getOffhandItem()?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT);break;
        }
        if(corpse.isEmpty()){corpse.discard();npc.huntVictim=null;npc.huntAfter=world.getGameTime()+CampRules.get().huntRest();}
        return true;
    }
    private static void eat(TribeNpc npc,ServerLevel world,CampLedger.Camp camp){
        if(!npc.behavior.equals("rest")&&!npc.behavior.equals("fire")||npc.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(camp.sites().first("fire",camp.home())))>16||world.getGameTime()<npc.nextMeal)return;
        for(var c:stores(world,camp))for(int i=0;i<c.getContainerSize();i++)if(CampRules.food(c.getItem(i))){c.removeItem(i,1);c.setChanged();npc.heal(1);npc.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(),.6F,1);npc.nextMeal=world.getGameTime()+1200;return;}
    }
    private static void tick(ServerLevel world){
        long now=world.getGameTime();if(now%20!=0)return;var map=LOADED.get(world);if(map==null)return;
        for(var id:List.copyOf(map.keySet()))if(active(world,id)&&Math.floorMod(id.hashCode(),4)==Math.floorMod(now/20,4)){
            var ledger=CampLedger.get(world);var camp=ledger.get(id);var raid=camp.sites().raid();
            if(!dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world)&&camp.culture().equals("pale")&&!camp.sites().places().containsKey("portal_frames_checked")){var repaired=CampPortalFrames.repair(world,camp);if(repaired!=null){ledger.sites(id,repaired);camp=ledger.get(id);}}
            if(!camp.sites().places().containsKey("storage_access_repaired")){var repaired=CampAccess.repair(world,camp);if(repaired!=null){ledger.sites(id,repaired);camp=ledger.get(id);}}
            if(!camp.culture().equals("neanderthal")){
                if(camp.sites().version()<4){var upgraded=CampPens.upgrade(world,camp);if(upgraded!=null){ledger.sites(id,upgraded);camp=ledger.get(id);}}
                if(camp.sites().version()>=4&&camp.sites().version()<5){var upgraded=CampArchitecture.upgrade(world,camp);if(upgraded!=null){ledger.sites(id,upgraded);camp=ledger.get(id);}}
                if(camp.sites().version()==5){var centred=CampArchitecture.center(world,camp);if(centred!=null)ledger.sites(id,centred);}
                camp=ledger.get(id);if(camp.sites().version()>=4&&!camp.sites().places().containsKey("low_pen")){var low=CampPens.lower(world,camp);if(low!=null){ledger.sites(id,low);camp=ledger.get(id);}}if(camp.sites().version()>=6&&!camp.sites().places().containsKey("workstations_removed")){
                    var cleaned=CampArchitecture.removeWorkstations(world,camp);if(cleaned!=null)ledger.sites(id,cleaned);
                }camp=ledger.get(id);if(!camp.sites().places().containsKey("grounded_fixtures")){var grounded=CampGrounding.repair(world,camp);if(grounded!=null)ledger.sites(id,grounded);}continue;
            }
            if(camp.sites().version()<3&&dev.primitivesurvival.storage.LargePots.migrateBarbarianCamp(world,camp)){var sites=camp.sites();ledger.sites(id,new CampSites(3,sites.radius(),sites.buildings(),sites.places(),sites.livestock(),sites.raid()));camp=ledger.get(id);}
            if(raid.after()==0){schedule(ledger,id,camp,now);continue;}
            if(!raid.target().isEmpty()){
                var members=raid.members().stream().map(s->world.getEntity(UUID.fromString(s))).filter(TribeNpc.class::isInstance).map(TribeNpc.class::cast).filter(TribeNpc::isAlive).toList();
                if(now-raid.started()>CampRules.get().raidDuration()||members.stream().anyMatch(n->!n.cargo.isEmpty()))members.forEach(n->{n.setTarget(null);n.retreating=true;});
                if(members.isEmpty()||members.stream().allMatch(n->n.raidTarget==null))schedule(ledger,id,camp,now);
            }else if(now>=raid.after())startRaid(world,id,null);
        }
    }
    private static void schedule(CampLedger ledger,UUID id,CampLedger.Camp camp,long now){long delay=CampRules.get().raidMin()+Math.floorMod(id.hashCode()^now,CampRules.get().raidMax()-CampRules.get().raidMin()+1);ledger.sites(id,camp.sites().withRaid(new CampSites.Raid(now+delay,camp.sites().raid().protectedUntil(),0,"",List.of())));}
    /** Bounded helper also exercised by server/client tests; automatic dispatch uses the same checks. */
    public static boolean startRaid(ServerLevel world,UUID source,UUID requested){
        var ledger=CampLedger.get(world);var camp=ledger.get(source);if(camp==null||!camp.culture().equals("neanderthal")||!active(world,source)||!camp.sites().raid().target().isEmpty())return false;
        var map=LOADED.get(world);if(map==null)return false;
        long running=map.keySet().stream().map(ledger::get).filter(Objects::nonNull).filter(c->!c.sites().raid().target().isEmpty()).count();if(running>=CampRules.get().concurrentRaids())return false;
        var target=map.keySet().stream().filter(id->requested==null||requested.equals(id)).filter(id->active(world,id)).map(id->Map.entry(id,ledger.get(id))).filter(e->!e.getValue().culture().equals("neanderthal")&&e.getValue().sites().raid().protectedUntil()<=world.getGameTime()&&e.getValue().home().distSqr(camp.home())<=CampRules.get().raidDistance()*CampRules.get().raidDistance()&&residents(world,e.getKey()).size()>=4).min(Comparator.comparingDouble(e->e.getValue().home().distSqr(camp.home()))).orElse(null);
        if(target==null)return false;var warriors=residents(world,source).stream().filter(n->n.job().equals("warrior")&&n.getTarget()==null).limit(4).toList();if(warriors.size()<2)return false;
        for(var n:warriors){n.raidTarget=target.getKey();n.retreating=false;n.destination=target.getValue().home();n.behavior="raid";}
        long now=world.getGameTime();ledger.sites(source,camp.sites().withRaid(new CampSites.Raid(camp.sites().raid().after(),camp.sites().raid().protectedUntil(),now,target.getKey().toString(),warriors.stream().map(n->n.getUUID().toString()).toList())));
        var tc=target.getValue();var tr=tc.sites().raid();ledger.sites(target.getKey(),tc.sites().withRaid(new CampSites.Raid(tr.after(),now+CampRules.get().raidProtection(),tr.started(),tr.target(),tr.members())));return true;
    }
    private static void raidMove(TribeNpc npc,ServerLevel world,CampLedger.Camp own){
        var target=CampLedger.get(world).get(npc.raidTarget);if(target==null||target.destroyed()||!active(world,npc.raidTarget)){npc.retreating=true;returnHome(npc,own);return;}
        npc.behavior="raid";npc.destination=target.sites().first("warehouse",target.home());
        if(npc.destination.distToCenterSqr(npc.position())>9)return;
        if(residents(world,npc.raidTarget).stream().anyMatch(n->n.guard()&&n.distanceToSqr(npc)<24*24))return;
        for(var store:stores(world,target))for(int i=0;i<store.getContainerSize();i++)if(CampRules.food(store.getItem(i))){var take=store.getItem(i).copyWithCount(Math.min(8,store.getItem(i).getCount()));var test=new SimpleContainer(java.util.stream.IntStream.range(0,8).mapToObj(s->npc.cargo.getItem(s).copy()).toArray(ItemStack[]::new));if(MaterialPouch.insert(test,take.copy())){store.removeItem(i,take.getCount());store.setChanged();for(int s=0;s<8;s++)npc.cargo.setItem(s,test.getItem(s));npc.retreating=true;return;}}
        npc.retreating=true;
    }
}
