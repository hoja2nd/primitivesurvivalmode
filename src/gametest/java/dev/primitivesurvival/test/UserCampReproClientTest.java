package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.tribes.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipFile;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;

/** Opens only an isolated extraction of the post-incident backup; the original world is never opened. */
public final class UserCampReproClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext c){
        var directory=c.computeOnClient(mc->mc.gameDirectory.toPath().resolve("saves/user-camp-repro").toAbsolutePath().normalize());
        try(var zip=new ZipFile("C:/Projects/PrimitiveSurvival/backups/survival/20261026-221615-349.zip")){
            Files.createDirectory(directory);var entries=zip.entries();String prefix="새로운 세계/";
            while(entries.hasMoreElements()){var entry=entries.nextElement();if(entry.isDirectory()||!entry.getName().startsWith(prefix)||entry.getName().endsWith("/session.lock"))continue;
                var target=directory.resolve(entry.getName().substring(prefix.length())).normalize();check(target.startsWith(directory),"Backup paths stay in the dedicated test save");Files.createDirectories(target.getParent());try(var in=zip.getInputStream(entry)){Files.copy(in,target);}
            }
        }catch(Exception e){throw new AssertionError(e);}
        var before=new ArrayList<Integer>();var after=new ArrayList<Integer>();var ticks=new ArrayList<Double>();var target=new AtomicReference<BlockPos>();
        try(var world=new TestWorldSaveImpl(c,directory).open()){
            c.runOnClient(mc->{mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);mc.options.enableVsync().set(false);mc.options.framerateLimit().set(120);mc.options.renderDistance().set(15);mc.options.simulationDistance().set(5);});
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.teleportTo(-459.275,72,1064.26);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Tribes.EGGS.get("tribesman")));p.inventoryMenu.broadcastChanges();});c.waitTicks(200);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var enemies=p.level().getEntitiesOfClass(TribeNpc.class,p.getBoundingBox().inflate(100),TribeNpc::barbarian);check(enemies.size()==7,"The saved incident area loads its seven real barbarians");var n=enemies.stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElseThrow();int x=n.getBlockX()+2,z=n.getBlockZ();target.set(new BlockPos(x,p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z));var at=target.get();p.teleportTo(at.getX()+2.5,at.getY()+1,at.getZ()+3.5);PrimitiveSurvival.LOGGER.info("USER_CAMP_REPRO_LOADED barbarians={} campIds={} spawnAt={}",enemies.size(),enemies.stream().map(TribeNpc::campId).distinct().count(),at);});c.waitTicks(40);
            var at=target.get();float[] look=new float[2];c.runOnClient(mc->{var d=new Vec3(at.getX()+.5,at.getY()-.01,at.getZ()+.5).subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(look[0],look[1]);
            for(int i=0;i<4;i++){c.waitTicks(20);before.add(c.computeOnClient(mc->mc.getFps()));}
            c.getInput().pressMouse(3);c.waitTicks(3);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.level().getEntitiesOfClass(TribeNpc.class,new AABB(at).inflate(20),n->!n.barbarian()).size()==1,"Exactly one normal tribesperson was spawned by the actual native egg");});c.takeScreenshot("user-backup-one-native-egg-in-real-barbarian-camp");
            for(int i=0;i<20;i++){c.waitTicks(20);after.add(c.computeOnClient(mc->mc.getFps()));world.getServer().runOnServer(s->ticks.add(s.getAverageTickTimeNanos()/1e6));if(i==1||i==8)c.takeScreenshot("user-backup-actual-combat-"+i);}
            PrimitiveSurvival.LOGGER.info("USER_CAMP_REPRO_PROFILE beforeFps={} afterFps={} serverAverageTickMs={}",before,after,ticks);
            check(after.stream().mapToInt(i->i).average().orElse(0)>Math.max(10,before.stream().mapToInt(i->i).average().orElse(0)*.35)&&ticks.stream().mapToDouble(i->i).max().orElse(0)<100,"The copied incident world remains responsive after exactly one normal spawn");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_USER_CAMP_REPRO_OK originalUntouched=true backupCopyOnly=true nativeEggCount=1");
    }
}
