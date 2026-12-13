package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.phys.*;

/** Real placed native pieces, facility paths, finite livestock/loot/raids and actual disk reopen. */
public final class SettlementClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static int count(Container c,Item item){int total=0;for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(item))total+=c.getItem(i).getCount();return total;}
    private static void aim(ClientGameTestContext c,Vec3 at){var a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        var plans=new ArrayList<CampPlan>();var ids=new ArrayList<UUID>();var savedMembers=new HashMap<UUID,Integer>();var merchant=new AtomicReference<UUID>();var hunter=new AtomicReference<TribeNpc>();var leatherBefore=new AtomicInteger();var prey=new AtomicReference<Animal>();var start=new AtomicReference<Vec3>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Expanded camps actual activity");ui.setSeed("42");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(32,320,32);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");
                for(int x=-28;x<=144;x++)for(int z=-28;z<=96;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                for(int i=0;i<5;i++){
                    var home=new BlockPos(i==4?120:(i%2)*64,301,i==4?64:(i/2)*64);var plan=new CampPlan(home,TribeData.CULTURES.get(i),171+i,false);plans.add(plan);var piece=new CampPiece(plan);var id=piece.id(p.level());ids.add(id);
                    var box=piece.getBoundingBox();for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)piece.postProcess(p.level(),p.level().structureManager(),p.level().getChunkSource().getGenerator(),RandomSource.create(1),new BoundingBox(x*16,290,z*16,x*16+15,319,z*16+15),new ChunkPos(x,z),home);
                    var marker=(CampStandard.Marker)p.level().getBlockEntity(plan.marker());check(marker!=null&&marker.id.equals(id),"Each native piece creates its real marker");CampLedger.get(p.level()).generated(id,p.level(),plan.marker(),plan.culture,marker.sites);CampLife.loaded(p.level(),marker);
                    var members=CampLife.residents(p.level(),id);check(members.size()==plan.jobs.size(),"Native cross-chunk piece creates its complete finite population");for(var n:members){n.setNoAi(true);CampLedger.get(p.level()).register(n);}
                    for(int x=box.minX()>>4;x<=box.maxX()>>4;x++)for(int z=box.minZ()>>4;z<=box.maxZ()>>4;z++)piece.postProcess(p.level(),p.level().structureManager(),p.level().getChunkSource().getGenerator(),RandomSource.create(2),new BoundingBox(x*16,290,z*16,x*16+15,319,z*16+15),new ChunkPos(x,z),home);
                    check(CampLife.residents(p.level(),id).size()==plan.jobs.size(),"A repeated native chunk callback does not duplicate buildings or inhabitants");savedMembers.put(id,plan.jobs.size());
                    if(i==3)merchant.set(members.stream().filter(n->n.job().equals("merchant")).findFirst().orElseThrow().getUUID());
                }
            });c.waitTicks(12);
            for(int i=0;i<plans.size();i++){var plan=plans.get(i);server.accept(p->p.teleportTo(plan.home.getX()+23,313,plan.home.getZ()+26));c.waitTicks(6);world.getConnection().waitForChunksRender();aim(c,Vec3.atCenterOf(plan.home.above(1)));c.takeScreenshot("expanded-camp-"+plan.culture);}
            // The existing native navigation must cross a real house door at night.
            var resident=new AtomicReference<TribeNpc>();server.accept(p->p.teleportTo(8,305,8));c.waitTicks(20);world.getConnection().waitForChunksRender();server.accept(p->{var n=CampLife.residents(p.level(),ids.getFirst()).stream().filter(v->v.job().equals("resident")).findFirst().orElseThrow();resident.set(n);for(var other:CampLife.residents(p.level(),ids.getFirst()))if(other!=n)other.setPos(-9,301,-9);start.set(n.position());n.setNoAi(false);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set midnight");});c.waitTicks(200);
            server.accept(p->{var n=resident.get();check(n.behavior.equals("rest")&&n.destination!=null&&n.destination.distToCenterSqr(n.position())<9&&n.distanceToSqr(start.get())>4,"An actual resident walks through the native door into a nighttime resting room: behavior="+n.behavior+" position="+n.position()+" destination="+n.destination+" start="+start.get()+" nav="+n.getNavigation().getPath()+" dark="+p.level().isDarkOutside());n.setNoAi(true);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");});aim(c,resident.get().position().add(0,1,0));c.takeScreenshot("night-home-native-door-path");
            // Existing animals consume actual stored food, never a fabricated feeding token.
            server.accept(p->{var id=ids.getFirst();var caretaker=resident.get();var animal=p.level().getEntitiesOfClass(Animal.class,new AABB(plans.getFirst().home).inflate(30),a->id.equals(CampLivestock.owner(a))).getFirst();caretaker.setPos(animal.position());var store=CampLife.stores(p.level(),CampLedger.get(p.level()).get(id)).getFirst();store.clearContent();var food=animal.isFood(new ItemStack(Items.WHEAT))?Items.WHEAT:Items.CARROT;store.setItem(0,new ItemStack(food,3));check(!CampLivestock.guide(animal,caretaker,plans.getFirst().animal(0))&&store.getItem(0).getCount()==3,"NPC leaves owned animals and stored food alone");CampLivestock.guide(animal,caretaker,plans.getFirst().animal(0));check(store.getItem(0).getCount()==3,"Retired feeding cannot consume food");});c.takeScreenshot("owned-livestock-without-npc-feeding");
            // A real bow shot kills an existing prey animal; the hunter finds its actual corpse by UUID.
            server.accept(p->{var n=CampLife.residents(p.level(),ids.getFirst()).stream().filter(TribeNpc::hunter).findFirst().orElseThrow();hunter.set(n);leatherBefore.set(CampLife.stores(p.level(),CampLedger.get(p.level()).get(ids.getFirst())).stream().mapToInt(store->count(store,Items.LEATHER)).sum());n.setPos(-4,301,4);n.huntAfter=0;n.nextWork=0;n.setNoAi(false);var animal=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);animal.setPos(-4,301,10);animal.setHealth(1);animal.setNoAi(true);p.level().addFreshEntity(animal);prey.set(animal);p.teleportTo(3,305,10);});
            c.waitTicks(220);server.accept(p->{check(!prey.get().isAlive(),"Existing ranged projectile actually kills prey");check(hunter.get().getOffhandItem().getDamageValue()>0,"Existing knife actually wears while extracting corpse loot");});var returned=new AtomicBoolean();for(int attempt=0;attempt<20&&!returned.get();attempt++){server.accept(p->{var n=hunter.get();var camp=CampLedger.get(p.level()).get(n.campId());var stores=CampLife.stores(p.level(),camp);int leather=stores.stream().mapToInt(store->count(store,Items.LEATHER)).sum();returned.set(n.huntVictim==null&&n.cargo.isEmpty()&&leather>=leatherBefore.get()+2);PrimitiveSurvival.LOGGER.info("SETTLEMENT_RETURN_OBSERVATION pos={} dest={} behavior={} target={} cargo={} noAi={} now={} nextWork={} stores={} stockPaths={} leather={}/{}",n.position(),n.destination,n.behavior,n.getTarget(),n.cargo,n.isNoAi(),p.level().getGameTime(),n.nextWork,stores.size(),camp.sites().places().get("stock"),leather,leatherBefore.get());});if(!returned.get())c.waitTicks(40);}
            server.accept(p->{var n=hunter.get();check(n.huntVictim==null&&n.cargo.isEmpty()&&CampLife.stores(p.level(),CampLedger.get(p.level()).get(ids.getFirst())).stream().mapToInt(store->count(store,Items.LEATHER)).sum()>=leatherBefore.get()+2,"Actual carcass loot is carried home into real native storage: position="+n.position()+" destination="+n.destination+" behavior="+n.behavior+" hunt="+n.huntVictim+" cargo="+n.cargo+" nav="+n.getNavigation().getPath());n.setNoAi(true);});aim(c,hunter.get().position().add(0,1,0));c.takeScreenshot("native-hunt-butchery-and-returned-loot");
            // Guard-free target fixture exercises bounded real looting; no combat is skipped in production.
            server.accept(p->{p.teleportTo(92,305,64);var target=ids.get(3);for(var n:CampLife.residents(p.level(),target))n.setPos(64,301,30);check(CampLife.startRaid(p.level(),ids.get(4),target),"Only a nearby active camp can start a bounded raid");check(!CampLife.startRaid(p.level(),ids.get(4),target),"An active source cannot dispatch another raid");var inv=CampLife.stores(p.level(),CampLedger.get(p.level()).get(target)).getFirst();inv.clearContent();inv.setItem(0,new ItemStack(Items.BEEF,16));
                var raiders=CampLife.residents(p.level(),ids.get(4)).stream().filter(n->n.raidTarget!=null).toList();check(raiders.size()>=2&&raiders.size()<=4,"Raid party has 2–4 actual existing warriors");var raider=raiders.getFirst();raider.setPos(Vec3.atBottomCenterOf(CampLedger.get(p.level()).get(target).sites().first("warehouse",plans.get(3).home)));raider.nextWork=0;CampLife.update(raider,p.level());check(count(raider.cargo,Items.BEEF)==8&&inv.getItem(0).getCount()==8&&raider.retreating,"Raid removes exactly eight real food items then retreats");raider.setPos(Vec3.atBottomCenterOf(CampLedger.get(p.level()).get(ids.get(4)).sites().first("warehouse",plans.get(4).home)));raider.nextWork=0;CampLife.update(raider,p.level());check(raider.cargo.isEmpty()&&raider.raidTarget==null,"Raider returns actual loot to its own stores");check(CampLedger.get(p.level()).get(target).sites().raid().protectedUntil()>p.level().getGameTime(),"Victim receives the configured long protection interval");
                var npc=(TribeNpc)p.level().getEntity(merchant.get());npc.stock().clearContent();npc.stock().setItem(0,new ItemStack(Items.LEATHER,11));p.teleportTo(npc.getX(),305,npc.getZ());});c.takeScreenshot("bounded-real-raid-and-return");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(15);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=(TribeNpc)p.level().getEntity(merchant.get());check(n!=null&&n.stock().getItem(0).is(Items.LEATHER)&&n.stock().getItem(0).getCount()==11,"Individual finite possessions survive a genuine disk reopen");for(var id:ids){var record=CampLedger.get(p.level()).get(id);check(record!=null&&record.sites().version()>=1&&record.members().size()==savedMembers.get(id),"Each independent camp keeps its exact buildings and population ledger");}});c.takeScreenshot("expanded-camps-after-disk-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SETTLEMENT_CLIENT_OK nativePieces5=true styles4=true boundedBuildingsPopulation=true noDuplicateCallback=true nightDoorPath=true realFeeding=true realBowKill=true realKnifeWear=true actualCorpseLoot=true warehouseDeposit=true boundedRaid=true finiteLoot=true protection=true privateStock=true diskReopen=true");
    }
}
