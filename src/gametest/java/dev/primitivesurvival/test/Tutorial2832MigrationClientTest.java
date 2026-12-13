package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.tutorial.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.combat.Sharpening;
import dev.primitivesurvival.fire.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import com.google.gson.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.client.gui.components.toasts.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class Tutorial2832MigrationClientTest implements FabricClientGameTest {
    private static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static boolean sameHouse(net.minecraft.world.level.block.state.BlockState expected,net.minecraft.world.level.block.state.BlockState actual){if(expected.is(Lanterns.STONE_BLOCK)&&actual.is(Lanterns.STONE_BLOCK))expected=expected.setValue(Lanterns.FUELED,actual.getValue(Lanterns.FUELED));return expected.equals(actual);}
    private static void warp(ClientGameTestContext c,TestSingleplayerContext w,double x,double z){w.getServer().runOnServer(s->w.getConnection().getServerPlayer().teleportTo(x,-60,z));c.waitTicks(8);}
    @Override public void runTest(ClientGameTestContext c){
        var directory=c.computeOnClient(mc->mc.gameDirectory.toPath().resolve("saves/"+TutorialLessons.FOLDER));
        Path oldCourse;
        try{
            oldCourse=Files.createTempDirectory(directory.getParent(),"old-v3-2832-");
            try(var zip=new java.util.zip.ZipInputStream(Files.newInputStream(Path.of("C:/Projects/PrimitiveSurvival/art/archive/tutorial-0.28.31/primitive-tutorial-v3.zip")))){for(var entry=zip.getNextEntry();entry!=null;entry=zip.getNextEntry()){var out=oldCourse.resolve(entry.getName()).normalize();check(out.startsWith(oldCourse),"Migration fixture remains isolated");Files.createDirectories(out.getParent());Files.write(out,zip.readAllBytes());}}
            var data=new TutorialRooms.Progress();data.finish(0);data.finish(1);for(String id:List.of("rope","chert_flakes","stone_knife","stone_axe","stone_hammer"))data.craft("primitive_survival:"+id);
            var saved=new net.minecraft.nbt.CompoundTag();saved.put("data",TutorialRooms.Progress.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,data).getOrThrow());var file=oldCourse.resolve("dimensions/minecraft/overworld/data/primitive_survival/tutorial_rooms_v2.dat");Files.createDirectories(file.getParent());net.minecraft.nbt.NbtIo.writeCompressed(saved,file);
        }catch(Exception e){throw new RuntimeException(e);}
        var oldSave=new TestWorldSaveImpl(c,oldCourse);
        try(var w=oldSave.open()){
            w.getConnection().waitForChunksRender();warp(c,w,28.5,.5);c.waitTicks(20);w.getServer().runOnServer(server->{var level=server.overworld();var data=level.getDataStorage().computeIfAbsent(TutorialRooms.TYPE);check(data.completed(0)&&data.completed(1)&&data.learned()==31,"Entrance update preserves completed rooms and learned crafts");check(level.getBlockState(TutorialNature.DARK_LIGHT).is(Blocks.GLOWSTONE)&&TutorialNature.SECOND.stream().allMatch(r->level.getBlockState(r.pos()).is(r.block())),"Existing course receives one light and moved natural materials");check(level.isEmptyBlock(new BlockPos(35,-60,-5))&&level.getBlockState(TutorialNature.DARK_RESIN).getValue(dev.primitivesurvival.world.Pines.PineLog.RESIN_LEVEL)==3,"Mature resin tree moves without duplication");level.removeBlock(TutorialNature.SECOND.getLast().pos(),false);level.setBlock(TutorialNature.DARK_RESIN,level.getBlockState(TutorialNature.DARK_RESIN).setValue(dev.primitivesurvival.world.Pines.PineLog.RESIN_LEVEL,0),3);level.setBlock(TutorialNature.DARK_LIGHT,Blocks.SEA_LANTERN.defaultBlockState(),3);});
            check(Files.isRegularFile(oldCourse.resolve("primitive-tutorial-backups/0.28.32/dark-entrance.dat")),"Original blocks are backed up before migration");warp(c,w,128,3.5);c.waitTicks(20);w.getServer().runOnServer(server->{for(int room=4;room<=5;room++)for(var e:TutorialHousing.blueprint(room).entrySet())check(sameHouse(e.getValue(),server.overworld().getBlockState(e.getKey())),"Unedited old tutorial house room="+room+" at="+e.getKey()+" expected="+e.getValue()+" actual="+server.overworld().getBlockState(e.getKey()));});for(int room=5;room<=6;room++)check(Files.isRegularFile(oldCourse.resolve("primitive-tutorial-backups/0.28.32/houses-room-"+room+".dat")),"Original house blocks are backed up");c.takeScreenshot("2832-existing-course-entrance-updated-with-progress");
        }
        try(var w=oldSave.open()){w.getConnection().waitForChunksRender();warp(c,w,28.5,.5);c.waitTicks(12);w.getServer().runOnServer(server->{var level=server.overworld();check(level.isEmptyBlock(TutorialNature.SECOND.getLast().pos())&&level.getBlockState(TutorialNature.DARK_RESIN).getValue(dev.primitivesurvival.world.Pines.PineLog.RESIN_LEVEL)==0&&level.getBlockState(TutorialNature.DARK_LIGHT).is(Blocks.SEA_LANTERN),"One-time entrance update never regenerates collected resources or overwrites later edits");});}
        PrimitiveSurvival.LOGGER.info("TUTORIAL2832_MIGRATION_OK");
    }
}
