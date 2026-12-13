package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

/** Actual live animals and NPC routes on a one-block, uneven pen, plus old property repair/reopen. */
public final class Camp275ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){c.waitTicks(4);float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        var id=UUID.randomUUID();var animals=new ArrayList<Animal>();var animalIds=new ArrayList<UUID>();var actors=new ArrayList<TribeNpc>();var eggTrack=new AtomicBoolean();var born=new AtomicReference<TribeNpc>();var savedBarrel=new AtomicReference<BlockPos>();var savedPot=new AtomicReference<BlockPos>();var savedLog=new AtomicReference<BlockPos>();var table=new AtomicReference<BlockPos>();var wheel=new AtomicReference<BlockPos>();var planRef=new AtomicReference<CampPlan>();TestWorldSave save;
        ServerEntityEvents.ENTITY_LOAD.register((entity,w)->{if(eggTrack.get()&&entity instanceof TribeNpc n){born.set(n);n.setNoAi(true);}});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Low livestock pens and grounded property275");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{
                p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");var heights=new HashMap<String,Integer>();
                for(int x=-36;x<=36;x++)for(int z=-36;z<=36;z++){int y=301+Math.floorDiv(x+16,16);heights.put(CampPlan.column(x,z),y);for(int ground=296;ground<y;ground++)p.level().setBlock(new BlockPos(x,ground,z),Blocks.STONE.defaultBlockState(),2);}
                var home=new BlockPos(0,302,0);var draft=new CampPlan(home,"woodland",42,false,heights);
                for(var building:draft.buildings){var at=draft.flatAt(building.x(),0,building.z());int floor=heights.get(CampPlan.column(at.getX(),at.getZ()));for(int dx=-3;dx<=4;dx++)for(int dz=-3;dz<=3;dz++){var pos=draft.flatAt(building.x()+dx,0,building.z()+dz);heights.put(CampPlan.column(pos.getX(),pos.getZ()),floor);}}
                var plan=new CampPlan(home,"woodland",42,false,heights);planRef.set(plan);plan.blocks().forEach((at,state)->p.level().setBlock(at,state,2));
                for(var at:plan.sites().places().get("ground_fixtures")){var state=p.level().getBlockState(at);if(savedBarrel.get()==null&&state.is(Blocks.BARREL))savedBarrel.set(at);if(savedPot.get()==null&&state.is(Blocks.DECORATED_POT))savedPot.set(at);if(savedLog.get()==null&&state.is(Blocks.OAK_LOG))savedLog.set(at);}
                check(savedBarrel.get()!=null&&savedPot.get()!=null&&savedLog.get()!=null,"The native camp has original freestanding barrel, pot and wooden bench");
                ((Container)p.level().getBlockEntity(savedBarrel.get())).setItem(26,new ItemStack(Items.DIAMOND,4));((Container)p.level().getBlockEntity(savedPot.get())).setItem(0,new ItemStack(Items.EMERALD,3));
                for(var at:List.of(savedBarrel.get(),savedPot.get(),savedLog.get()))for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){var column=at.offset(dx,0,dz);p.level().setBlock(column.below(7),Blocks.STONE.defaultBlockState(),2);for(int depth=1;depth<=6;depth++)p.level().setBlock(column.below(depth),Blocks.AIR.defaultBlockState(),2);}
                var places=new LinkedHashMap<>(plan.sites().places());places.remove("workstations_removed");var room=plan.buildings.stream().filter(b->b.use().equals("workshop")).findFirst().orElseThrow();table.set(plan.at(room.x()-1,0,room.z()-1));wheel.set(plan.at(room.x()+1,0,room.z()-1));p.level().setBlock(table.get(),Blocks.CRAFTING_TABLE.defaultBlockState(),2);p.level().setBlock(wheel.get(),Blocks.GRINDSTONE.defaultBlockState(),2);
                var sites=new CampSites(6,plan.radius,plan.buildings.size(),places,Map.of(),CampSites.Raid.EMPTY);((CampStandard.Marker)p.level().getBlockEntity(plan.marker())).configure(id,"woodland",sites);CampLedger.get(p.level()).generated(id,p.level(),plan.marker(),"woodland",sites);var pen=PenNavigation.pen(id,CampLedger.get(p.level()).get(id));
                for(int i=0;i<6;i++){var n=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.STRUCTURE);n.configure(id,"woodland",plan.marker(),false);n.job(i==0?"craftsman":"resident");n.setPos(Vec3.atBottomCenterOf(pen.stand(p.level(),2)));n.behavior="herd";n.destination=pen.stand(p.level(),2);p.level().addFreshEntity(n);actors.add(n);}
                int i=0;for(var type:List.of(EntityTypes.COW,EntityTypes.SHEEP,EntityTypes.PIG,EntityTypes.CHICKEN,EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL)){
                    var animal=(Animal)type.create(p.level(),EntitySpawnReason.STRUCTURE);var at=pen.centre().offset(i%3-1,0,i/3-1);int y=heights.get(CampPlan.column(at.getX(),at.getZ()));animal.setPos(at.getX()+.5,y,at.getZ()+.5);animal.setPersistenceRequired();if(animal instanceof AbstractHorse horse)horse.setTamed(true);CampLivestock.assign(animal,id,pen.centre());p.level().addFreshEntity(animal);animals.add(animal);animalIds.add(animal.getUUID());i++;
                }
                var lookout=pen.stand(p.level(),8);p.teleportTo(pen.centre().getX()+12.5,pen.centre().getY()+16,pen.centre().getZ()+12.5);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WHEAT));p.inventoryMenu.broadcastChanges();
            });
            aim(c,Vec3.atCenterOf(planRef.get().sites().first("pen",planRef.get().home)));c.waitTicks(100);c.takeScreenshot("single-height-fences-follow-uneven-ground");
            server.accept(p->{var camp=CampLedger.get(p.level()).get(id);var pen=PenNavigation.pen(id,camp);var gate=p.level().getBlockState(pen.gate());check(gate.getBlock() instanceof FenceGateBlock,"The native gate survives the low-pen setup");p.level().setBlock(pen.gate(),gate.setValue(FenceGateBlock.OPEN,true),3);check(p.level().getBlockState(table.get()).isAir()&&p.level().getBlockState(wheel.get()).isAir(),"The real loaded-camp ticker removes original workstations");check(camp.sites().places().containsKey("grounded_fixtures"),"The real camp ticker completes grounding over the pit");
                check(((Container)p.level().getBlockEntity(savedBarrel.get().below(6))).getItem(26).getCount()==4&&((Container)p.level().getBlockEntity(savedPot.get().below(6))).getItem(0).getCount()==3&&p.level().getBlockState(savedLog.get().below(6)).is(Blocks.OAK_LOG),"Complete actual block inventories and bench survive the automatic six-block descent");
            });c.takeScreenshot("open-one-block-gate-without-npc-caretakers");
            for(int sample=0;sample<20;sample++){
                c.waitTicks(20);int index=sample;server.accept(p->{var pen=PenNavigation.pen(id,CampLedger.get(p.level()).get(id));for(var a:animals){check(pen.horizontal(a.getX(),a.getZ(),-.5),"All eight live species remain inside the open one-block pen");if(index%2==0)a.push(pen.out().getStepX()*.5,0,pen.out().getStepZ()*.5);}check(actors.stream().noneMatch(n->n.behavior.equals("herd")||n.getVehicle() instanceof Animal),"Six real NPCs never feed, herd or ride livestock");});
            }
            server.accept(p->{var pen=PenNavigation.pen(id,CampLedger.get(p.level()).get(id));long dispersed=actors.stream().filter(n->pen.gate().distToCenterSqr(n.position())>25).count();check(dispersed>=3,"Former caretakers leave the gate for their ordinary activities; dispersed="+dispersed);PrimitiveSurvival.LOGGER.info("CAMP275_LIVE_PEN species={} openGateTicks=400 impulseRounds=10 dispersedNPCs={} oneHigh=true",animals.size(),dispersed);});c.takeScreenshot("live-eight-species-remain-in-open-low-pen");
            // A real spawn-egg use, followed by the first AI initialization, keeps its UUID roll.
            server.accept(p->{var at=new BlockPos(0,301,-28);p.teleportTo(-2,302,-28);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Tribes.EGGS.get("tribesman")));p.inventoryMenu.broadcastChanges();eggTrack.set(true);});aim(c,new Vec3(.5,301.99,-27.5));c.getInput().pressMouse(3);world.getServer().waitFor(s->born.get()!=null);eggTrack.set(false);
            server.accept(p->{var n=born.get();n.setNoAi(false);n.tick();n.setNoAi(true);var r=TribeLoadouts.roll(n.getUUID());check(TribeLoadouts.metal(n.getMainHandItem())==r.metal()&&(!n.getItemBySlot(EquipmentSlot.HEAD).isEmpty()||!n.getItemBySlot(EquipmentSlot.CHEST).isEmpty())==r.armor(),"Actual native spawn-egg use matches natural initial equipment probabilities after AI initialization");});c.takeScreenshot("actual-spawn-egg-shares-natural-loadout-roll");
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        }finally{eggTrack.set(false);}
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var camp=CampLedger.get(p.level()).get(id);var pen=PenNavigation.pen(id,camp);check(camp.sites().places().containsKey("low_pen")&&camp.sites().places().containsKey("grounded_fixtures")&&((Container)p.level().getBlockEntity(savedBarrel.get().below(6))).getItem(26).getCount()==4,"Actual disk reopen keeps low fences, repaired coordinates and the exact original stock");for(var uuid:animalIds){var a=(Animal)p.level().getEntity(uuid);check(a!=null&&id.equals(CampLivestock.owner(a))&&pen.horizontal(a.getX(),a.getZ(),-.5),"Every owned animal remains saved inside its open pen");}});}
        if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader actually active for low pens and grounded furnishings");}catch(Exception e){throw new AssertionError(e);}});
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_CAMP275_OK liveSpecies8=true gateOpen400ticks=true nativeImpulses=true oneHighUneven=true noNPCCare6=true workstationsAutoRemoved=true pitGrounding6=true exactNativeStock=true actualSpawnEgg=true reload=true diskReopen=true iris={}",FabricLoader.getInstance().isModLoaded("iris"));
    }
}
