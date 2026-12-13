package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.mounts.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class Shore2710ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        var horse=new AtomicReference<AbstractHorse>();var owner=new AtomicReference<ServerPlayer>();var previous=new AtomicReference<Vec3>();var tracking=new AtomicBoolean();var distance=new AtomicReference<Double>(0.0);var idle=new AtomicInteger();var longestIdle=new AtomicInteger();
        ServerTickEvents.END_SERVER_TICK.register(s->{if(!tracking.get()||owner.get()==null||owner.get().level().getServer()!=s)return;var h=horse.get();double delta=h.position().subtract(previous.get()).horizontalDistance();distance.set(distance.get()+delta);previous.set(h.position());boolean interior=h.getX()>-40&&h.getX()<40&&h.getZ()>-8&&h.getZ()<54;if(delta<.01&&!h.isStanding()&&Mounts.state(h).elapsed()>22&&interior){longestIdle.set(Math.max(longestIdle.get(),idle.incrementAndGet()));}else idle.set(0);});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Pictured birch shore gallop2710");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();var origin=new AtomicReference<Vec3>();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();owner.set(p);p.setGameMode(GameType.SURVIVAL);Shore2710Fixture.load(p.level());s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.teleportTo(-16.5,90,16.5);});c.waitTicks(15);
            for(int yaw:new int[]{0,90,180,270}){
                world.getServer().runOnServer(s->{tracking.set(false);var p=world.getConnection().getServerPlayer();p.stopRiding();if(horse.get()!=null)horse.get().discard();var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.225);h.setPos(-16.5,p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,-17,16),16.5);h.setYRot(yaw);h.getRandom().setSeed(2710+yaw);p.level().addFreshEntity(h);horse.set(h);origin.set(h.position());Mounts.state(h).capture();p.startRiding(h);Mounts.state(h).begin(p);previous.set(h.position());distance.set(0.0);idle.set(0);longestIdle.set(0);tracking.set(true);PrimitiveSurvival.LOGGER.info("SHORE2710_START yaw={} pos={}",yaw,h.position());});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));c.waitTicks(150);
                world.getServer().runOnServer(s->{tracking.set(false);var h=horse.get();PrimitiveSurvival.LOGGER.info("SHORE2710_RESULT yaw={} pos={} advance={} travelled={} longestIdle={} pathDone={} standing={} riding={}",yaw,h.position(),h.position().subtract(origin.get()).horizontalDistance(),distance.get(),longestIdle.get(),h.getNavigation().isDone(),h.isStanding(),Mounts.state(h).riding());check(distance.get()>18&&h.position().subtract(origin.get()).horizontalDistance()>6,"Every tested departure makes real progress through the pictured shore instead of staying at its initial terrace");check(longestIdle.get()<50,"No prolonged stationary state inside the copied terrain, excluding actual rearing and the artificial snapshot boundary");check(!h.isInWater()&&h.getY()>58,"The mount stays on the actual dry terrain without forcing through the shore or a cliff");});c.takeScreenshot("2710-shore-gallop-heading-"+yaw);
            }
        }finally{tracking.set(false);owner.set(null);}
        PrimitiveSurvival.LOGGER.info("SHORE2710_CLIENT_DONE");
    }
}
