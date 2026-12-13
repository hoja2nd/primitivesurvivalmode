package dev.primitivesurvival.test;
import static dev.primitivesurvival.test.Gallop2810Probe.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class Gallop2810ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void scene(ServerLevel w,int kind){
        // Broad floor keeps the real continuously moving rider in the fixture after turning around a wall.
        for(int x=-160;x<=160;x++)for(int z=-60;z<=420;z++){
            int rise=kind==1?Math.max(0,Math.min(4,z/8)):0;
            for(int y=0;y<=rise;y++)w.setBlock(new BlockPos(kind*1000+x,220+y,z),Blocks.STONE.defaultBlockState(),2);
        }
        if(kind==2)for(int x=-16;x<=16;x++)for(int z=-3;z<=90;z++)for(int y=221;y<=226;y++)w.setBlock(new BlockPos(kind*1000+x,y,z),Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true),2);
        if(kind==3)for(int x=-3;x<=3;x++)for(int y=221;y<=228;y++)w.setBlock(new BlockPos(kind*1000+x,y,12),Blocks.STONE.defaultBlockState(),2);
    }
    @Override public void runTest(ClientGameTestContext c){
        var active=new AtomicBoolean();var started=new AtomicBoolean();var last=new AtomicReference<Vec3>();var distance=new AtomicReference<>(0D);var count=new AtomicInteger();var maxIdle=new AtomicInteger();var idle=new AtomicInteger();var rearMoved=new AtomicInteger();
        ServerTickEvents.END_SERVER_TICK.register(s->{var h=monitored;if(!active.get()||h==null||h.level().getServer()!=s||h.isRemoved())return;if(!started.get()){if(!h.isSprinting()){check(Mounts.state(h).elapsed()<10,"Native goal starts after newly teleported chunks begin ticking");last.set(h.position());return;}started.set(true);}double step=h.position().subtract(last.get()).horizontalDistance();distance.set(distance.get()+step);last.set(h.position());int t=count.incrementAndGet();if(t>8){if(step<.1)maxIdle.set(Math.max(maxIdle.get(),idle.incrementAndGet()));else idle.set(0);if(h.isStanding()&&step>.1)rearMoved.incrementAndGet();}check(h.isSprinting()&&!h.isImmobile()&&h.getNavigation().getPath()==null&&!h.noPhysics,"Native forward intent: sprint="+h.isSprinting()+" immobile="+h.isImmobile()+" path="+h.getNavigation().getPath()+" noPhysics="+h.noPhysics+" elapsed="+Mounts.state(h).elapsed());});
        TestWorldSave save;UUID[] savedId={null};int[] elapsed={0},required={0};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Continuous direct mounted gallop2810");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            for(int kind=0;kind<4;kind++){
                int terrain=kind;server.accept(p->{active.set(false);if(monitored!=null){p.stopRiding();monitored.discard();}p.setGameMode(GameType.SURVIVAL);p.setHealth(p.getMaxHealth());scene(p.level(),terrain);var h=Gallop2810Cases.horse(p,EntityTypes.HORSE,new Vec3(terrain*1000+.5,221,.5));monitored=h;last.set(h.position());distance.set(0D);count.set(0);started.set(false);idle.set(0);maxIdle.set(0);rearMoved.set(0);pathSearches=0;active.set(true);});c.waitFor(mc->mc.player.getVehicle()!=null);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(8);c.takeScreenshot("2810-terrain-"+kind+"-initial-rear-keeps-running");c.waitTicks(70);c.takeScreenshot("2810-terrain-"+kind+"-continuous-direct-sprint");c.waitTicks(70);c.takeScreenshot("2810-terrain-"+kind+"-later-rear-keeps-running");
                server.accept(p->{active.set(false);check(distance.get()>55&&pathSearches==0&&(terrain!=0||rearMoved.get()>5),"Actual moving rider traverses terrain/rears without any path search: kind="+terrain+" distance="+distance.get()+" searches="+pathSearches+" rearMoved="+rearMoved.get());if(terrain==0)check(maxIdle.get()==0,"Flat gallop never pauses, including rearing");else check(maxIdle.get()<25,"Terrain collision causes only a bounded physical turn/jump, not a route wait");PrimitiveSurvival.LOGGER.info("GALLOP2810_REAL terrain={} distance={} maxIdle={} rearMovingTicks={} pathSearches={} elapsed={}",terrain,distance.get(),maxIdle.get(),rearMoved.get(),pathSearches,Mounts.state(monitored).elapsed());});
                server.accept(p->{p.stopRiding();Mounts.state(monitored).tick();check(!monitored.isSprinting()&&!Mounts.state(monitored).riding(),"Actual dismount clears automatic sprint and old taming session");monitored.discard();monitored=null;});

            }
            server.accept(p->{scene(p.level(),0);monitored=Gallop2810Cases.horse(p,EntityTypes.HORSE,new Vec3(.5,221,.5));pathSearches=0;});c.waitFor(mc->mc.player.getVehicle()!=null);c.waitTicks(35);server.accept(p->{savedId[0]=monitored.getUUID();elapsed[0]=Mounts.state(monitored).elapsed();required[0]=Mounts.state(monitored).required();check(monitored.isSprinting()&&pathSearches==0,"Saved active run has no path and real sprint state");});c.takeScreenshot("2810-active-run-before-real-disk-reopen");monitored=null;
        }finally{active.set(false);monitored=null;}
        try(var world=save.open()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var h=(AbstractHorse)p.getVehicle();check(h!=null&&h.getUUID().equals(savedId[0])&&Mounts.state(h).riding()&&Mounts.state(h).required()==required[0]&&Mounts.state(h).elapsed()>=elapsed[0],"Native player/root-vehicle disk reopen restores exact mount and in-progress deadline");monitored=h;last.set(h.position());pathSearches=0;});c.waitTicks(16);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(monitored.position().subtract(last.get()).horizontalDistance()>5&&monitored.isSprinting()&&pathSearches==0,"Actual restored rider resumes forward gallop immediately");});c.takeScreenshot("2810-real-disk-reopen-resumed-continuous-run");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(Exception e){throw new AssertionError(e);}});
        }finally{active.set(false);monitored=null;}
        PrimitiveSurvival.LOGGER.info("GALLOP2810_CLIENT_OK zeroNativePathSearches=true directContinuousSprint=true rearingWithoutPause=true nativeStepsLeavesWall=true actualDismountCleanup=true realRiddenRootVehicleReopen=true");
    }
}
