package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.world.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class Leaves2711ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        var horse=new AtomicReference<AbstractHorse>();var active=new AtomicBoolean();var touch=new AtomicInteger();var idle=new AtomicInteger();var longest=new AtomicInteger();var last=new AtomicReference<Vec3>();
        ServerTickEvents.END_SERVER_TICK.register(s->{var h=horse.get();if(!active.get()||h==null||h.level().getServer()!=s)return;if(Foliage.touching(h))touch.incrementAndGet();double moved=h.position().subtract(last.get()).horizontalDistance();last.set(h.position());if(moved<.01&&!h.isStanding()&&Mounts.state(h).elapsed()>22)longest.set(Math.max(longest.get(),idle.incrementAndGet()));else idle.set(0);check(!h.isInWater(),"The leaf fix never forces the mount into water");});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Continuous gallop through dense leaves2711");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-20;x<=20;x++)for(int z=-10;z<=160;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);
                for(int x=-16;x<=16;x++)for(int z=-2;z<=60;z++)for(int y=221;y<=226;y++)p.level().setBlock(new BlockPos(x,y,z),(z%3==0?Blocks.BIRCH_LEAVES:z%3==1?Pines.LEAVES:Yews.LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),2);
                var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(.5,221,.5);h.setYRot(0);h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.225);h.getRandom().setSeed(2711);p.level().addFreshEntity(h);horse.set(h);p.teleportTo(.5,221,-2);Mounts.state(h).capture();p.startRiding(h);Mounts.state(h).begin(p);last.set(h.position());active.set(true);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitFor(mc->mc.player.getVehicle()!=null);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(30);c.takeScreenshot("2711-horse-starts-and-moves-inside-dense-leaves");c.waitTicks(95);
            world.getServer().runOnServer(s->{var h=horse.get();active.set(false);PrimitiveSurvival.LOGGER.info("LEAVES2711_GALLOP z={} leafContactTicks={} longestIdle={} elapsed={}",h.getZ(),touch.get(),longest.get(),Mounts.state(h).elapsed());check(h.getZ()>60&&touch.get()>35&&longest.get()<10&&Mounts.state(h).riding(),"The real ridden horse crosses the full leaf wall continuously, without leaf-driven hesitation");});c.takeScreenshot("2711-horse-exits-the-dense-leaf-field");
        }finally{active.set(false);}
        PrimitiveSurvival.LOGGER.info("LEAVES2711_CLIENT_OK startsInsideLeaves=true denseCanopyTraversal=true noLeafDrivenStops=true nativePhysics=true");
    }
}
