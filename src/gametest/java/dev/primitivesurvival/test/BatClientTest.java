package dev.primitivesurvival.test;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
public final class BatClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        var id=new AtomicReference<UUID>();var start=new AtomicReference<Vec3>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-35;x<=35;x++)for(int z=-35;z<=35;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);var b=EntityTypes.BAT.create(p.level(),EntitySpawnReason.COMMAND);b.setPos(.5,303,12.5);b.setResting(false);b.setPersistenceRequired();p.level().addFreshEntity(b);id.set(b.getUUID());start.set(b.position());});c.waitTicks(70);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var b=(Bat)p.level().getEntity(id.get());var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,p.level().registryAccess());b.saveWithoutId(out);check(b.position().distanceTo(start.get())>2&&b.distanceTo(p)>14,"Native bat flight physically moves away from the survival player");check(out.buildResult().getStringOr("PrimitiveBatThreat","").equals(p.getUUID().toString()),"Bat saves a bounded per-entity threat UUID");});c.takeScreenshot("native-bat-threat-flight");save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(5);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var b=(Bat)p.level().getEntity(id.get());check(b!=null&&!b.isResting(),"Native bat and its active escape survive real disk reopen");});c.takeScreenshot("bat-after-real-reopen");}
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_BAT_CLIENT_OK nativeFlight=true physicalEscape=true threatSaved=true actualDiskReopen=true");
    }
}
