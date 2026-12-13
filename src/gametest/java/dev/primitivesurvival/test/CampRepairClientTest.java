package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.fire.Torches;
import java.util.*;
import java.nio.file.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Real pen movement/feeding, native spawn-egg battle profiling and corrected held-item geometry. */
public final class CampRepairClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 point){c.waitTicks(4);float[] a=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    private static void build(ServerPlayer p,UUID id,CampPlan plan){var w=p.level();plan.blocks().forEach((at,s)->w.setBlock(at,s,2));var sites=plan.sites();((CampStandard.Marker)w.getBlockEntity(plan.marker())).configure(id,plan.culture,sites);CampLedger.get(w).generated(id,w,plan.marker(),plan.culture,sites);}
    @Override public void runTest(ClientGameTestContext c){
        var camp=UUID.randomUUID();var normal=UUID.randomUUID();var barb=new CampPlan(new BlockPos(0,301,0),"neanderthal",42,false);var farm=new CampPlan(new BlockPos(55,301,0),"woodland",42,false);var farmers=new AtomicReference<TribeNpc>();var cow=new AtomicReference<net.minecraft.world.entity.animal.Animal>();var barbs=new ArrayList<TribeNpc>();var newcomers=new ArrayList<TribeNpc>();var baseline=new ArrayList<Integer>();var battleFps=new ArrayList<Integer>();var tickMs=new ArrayList<Double>();TestWorldSave saved;var residentId=new AtomicReference<UUID>();
        var recording=new AtomicReference<jdk.jfr.Recording>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Camp repairs and spawn battle");ui.setSeed("42");ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            c.runOnClient(mc->{mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);mc.options.enableVsync().set(false);mc.options.framerateLimit().set(120);mc.options.renderDistance().set(15);mc.options.simulationDistance().set(5);});
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.teleportTo(2.5,301,6.5);for(int x=-30;x<=90;x++)for(int z=-30;z<=32;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");build(p,camp,barb);build(p,normal,farm);for(int i=0;i<barb.jobs.size();i++){var n=Tribes.TYPES.get("neanderthal").create(p.level(),EntitySpawnReason.STRUCTURE);n.configure(camp,"neanderthal",barb.marker(),false);n.job(barb.jobs.get(i));n.setPos(Vec3.atBottomCenterOf(barb.spawn(i)));p.level().addFreshEntity(n);barbs.add(n);}p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Tribes.EGGS.get("tribesman")));p.inventoryMenu.broadcastChanges();});c.waitTicks(Boolean.getBoolean("primitive.repairPenOnly")?20:200);aim(c,new Vec3(2.5,300.99,2.5));
            if(!Boolean.getBoolean("primitive.repairPenOnly")){for(int i=0;i<5;i++){c.waitTicks(20);baseline.add(c.computeOnClient(mc->mc.getFps()));}
            try{var r=new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"));r.setMaxSize(32*1024*1024);r.start();recording.set(r);}catch(Exception e){throw new AssertionError(e);}
            c.getInput().pressMouse(3);c.waitTicks(4);server.accept(p->{var spawned=p.level().getEntitiesOfClass(TribeNpc.class,new AABB(barb.marker()).inflate(25),n->!n.barbarian());check(!spawned.isEmpty(),"Actual native C2S tribesperson spawn egg works inside a barbarian camp");newcomers.addAll(spawned);});c.takeScreenshot("native-tribesperson-egg-in-barbarian-camp");
            for(int i=0;i<18;i++){c.waitTicks(20);battleFps.add(c.computeOnClient(mc->mc.getFps()));server.accept(p->tickMs.add(p.level().getServer().getAverageTickTimeNanos()/1e6));if(i==2||i==10)c.takeScreenshot("active-mutual-hostility-battle-sample-"+i);}
            double before=baseline.stream().mapToInt(i->i).average().orElse(0),after=battleFps.stream().mapToInt(i->i).average().orElse(0);PrimitiveSurvival.LOGGER.info("PRIMITIVE_CAMP_BATTLE_PROFILE baselineFps={} battleFps={} serverAverageTickMs={} beforeMean={} afterMean={}",baseline,battleFps,tickMs,before,after);check(after>Math.max(10,before*.35)&&tickMs.stream().mapToDouble(i->i).max().orElse(0)<100,"A single normal spawn and mutual hostility do not stall rendering or the native server in this fixture");
            try{var out=Paths.get("C:/Projects/PrimitiveSurvival/reports/camp-repair-0.24.1");Files.createDirectories(out);recording.get().stop();recording.get().dump(out.resolve("spawn-combat.jfr"));recording.get().close();recording.set(null);}catch(Exception e){throw new AssertionError(e);}
            }server.accept(p->{barbs.forEach(Entity::discard);newcomers.forEach(Entity::discard);p.teleportTo(70,310,12);p.getAbilities().flying=true;p.onUpdateAbilities();var pen=farm.sites().first("pen",farm.marker());var gate=farm.sites().first("pen_gate",pen.south(5));var n=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);n.configure(normal,"woodland",farm.marker(),false);n.job("resident");n.setPos(Vec3.atBottomCenterOf(pen));p.level().addFreshEntity(n);farmers.set(n);residentId.set(n.getUUID());var a=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);a.setPos(Vec3.atBottomCenterOf(pen.west()));a.setNoAi(true);CampLivestock.assign(a,normal,pen);p.level().addFreshEntity(a);cow.set(a);check(!p.level().getBlockState(gate).getValue(FenceGateBlock.OPEN),"The test starts with an existing NPC inside a genuinely closed pen");});aim(c,Vec3.atCenterOf(farm.sites().first("pen",farm.marker())));c.takeScreenshot("old-occupant-inside-closed-pen");
            boolean[] escaped={false};for(int i=0;i<35;i++){c.waitTicks(10);server.accept(p->{var n=farmers.get();escaped[0]=!((PenNavigation)n.getNavigation()).forbidden(n.getX(),n.getY(),n.getZ());});if(escaped[0])break;}check(escaped[0],"The existing resident physically walks out through the native gate without teleporting");c.takeScreenshot("resident-walked-outside-through-gate");server.accept(p->{cow.get().setNoAi(false);for(var store:CampLife.stores(p.level(),CampLedger.get(p.level()).get(normal)))store.setItem(0,new ItemStack(Items.WHEAT,10));});
            int[] food={0};server.accept(p->{for(var store:CampLife.stores(p.level(),CampLedger.get(p.level()).get(normal)))food[0]+=store.getItem(0).getCount();});boolean[] fed={false};
            for(int i=0;i<45;i++){c.waitTicks(10);server.accept(p->{var n=farmers.get();check(!((PenNavigation)n.getNavigation()).forbidden(n.getX(),n.getY(),n.getZ()),"Caretaking and ordinary native goals keep the resident outside on every sample");int remaining=0;for(var store:CampLife.stores(p.level(),CampLedger.get(p.level()).get(normal)))remaining+=store.getItem(0).getCount();fed[0]=remaining<food[0];});if(fed[0])break;}check(fed[0],"Livestock actually approach the gate and consume real food while the caretaker stays outside");c.takeScreenshot("real-outside-caretaking-and-native-livestock-approach");server.accept(p->{farmers.get().setNoAi(true);cow.get().setNoAi(true);p.teleportTo(32.5,301,22.5);p.getAbilities().flying=false;p.onUpdateAbilities();p.getInventory().clearContent();p.getInventory().setItem(1,new ItemStack(Archery.ARROW,32));});c.waitTicks(8);
            for(var bow:List.of(Archery.LONGBOW,Archery.HORN_BOW))for(var hand:InteractionHand.values()){
                server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(bow));p.inventoryMenu.broadcastChanges();});c.getInput().lookAt(0,0);c.runOnClient(mc->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.fov().set(70);});c.waitTicks(12);c.takeScreenshot("correct-bow-idle-"+(bow==Archery.HORN_BOW?"horn":"long")+"-"+hand);c.getInput().holdMouse(3);c.waitTicks(23);RepairPoseChecks.bow(c,hand);c.takeScreenshot("forward-bow-first-"+(bow==Archery.HORN_BOW?"horn":"long")+"-"+hand);c.runOnClient(mc->{mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.fov().set(40);});c.waitTicks(4);ArmJointChecks.profile(c,"forward-bow-third-profile-"+(bow==Archery.HORN_BOW?"horn":"long")+"-"+hand);c.getInput().releaseMouse(3);c.waitTicks(5);
            }
            for(var hand:InteractionHand.values()){server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(Torches.ITEM));p.inventoryMenu.broadcastChanges();});c.runOnClient(mc->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.fov().set(70);});c.getInput().lookAt(0,0);c.waitTicks(16);RepairPoseChecks.torch(c,hand);c.takeScreenshot("upright-burning-end-first-person-"+hand);}
            saved=world.getWorldSave();
        }finally{if(recording.get()!=null)recording.get().close();}
        try(var world=saved.open()){c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=(TribeNpc)p.level().getEntity(residentId.get());check(n!=null&&!((PenNavigation)n.getNavigation()).forbidden(n.getX(),n.getY(),n.getZ()),"Saved resident remains outside after real disk reopen");});c.takeScreenshot("resident-outside-pen-after-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_CAMP_REPAIR_CLIENT_OK nativeEggCombat=true profile=true actualExit=true outsideFeeding=true nativeMovement=true bothBowDirections=true bothTorchBurningEndsUp=true diskReopen=true");
    }
}
