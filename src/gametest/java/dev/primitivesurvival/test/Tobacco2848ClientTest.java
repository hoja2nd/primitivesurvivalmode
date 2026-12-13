package dev.primitivesurvival.test;

import dev.primitivesurvival.tobacco.TobaccoPlants;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;

public final class Tobacco2848ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        Tobacco2848Probe.reset();TestWorldSave save;var plants=new ArrayList<BlockPos>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("6425483103693538133");ui.setName("Actual unlit savanna generation2848");ui.setAllowCommands(true);}).create()){
            var sample=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var w=p.level();p.setGameMode(GameType.CREATIVE);var found=w.findClosestBiome3d(b->b.is(Biomes.SAVANNA),new BlockPos(1000,80,1500),8192,32,64);check(found!=null,"User's Normal seed has savanna");int cx=found.getFirst().getX()>>4,cz=found.getFirst().getZ()>>4,count=0,columns=0;
                for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){w.getChunk(cx+dx,cz+dz);for(int x=(cx+dx)*16;x<(cx+dx+1)*16;x++)for(int z=(cz+dz)*16;z<(cz+dz+1)*16;z++){var at=new BlockPos(x,w.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z),z);if(w.getBiome(at).is(Biomes.SAVANNA)||w.getBiome(at).is(Biomes.SAVANNA_PLATEAU)){columns++;if(w.getBlockState(at).is(TobaccoPlants.CROP)){count++;plants.add(at);sample.compareAndSet(null,at);}}}}
                dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("TOBACCO2848_GENERATION seed={} chunks=25 columns={} finalCrops={} realRegionCalls={} unlitAttempts={} unlitAccepted={} allAccepted={}",w.getSeed(),columns,count,Tobacco2848Probe.calls.get(),Tobacco2848Probe.unlit.get(),Tobacco2848Probe.unlitAccepted.get(),Tobacco2848Probe.accepted.get());check(Tobacco2848Probe.unlit.get()>20,"Actual FEATURES stage has incomplete lighting");check(Tobacco2848Probe.unlitAccepted.get()>10,"Suitable tobacco is accepted repeatedly before lighting runs");check(count>=Math.max(8,columns/256),"Natural plants are widespread across the scanned savanna, not just a single lit edge");Tobacco2848Probe.active=false;var at=sample.get();p.teleportTo(at.getX()+.5,at.getY()+1,at.getZ()-3);p.getAbilities().flying=true;p.onUpdateAbilities();w.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
            });world.getConnection().waitForChunksRender();Revision2838ClientTest.aim(c,net.minecraft.world.phys.Vec3.atCenterOf(sample.get()));c.takeScreenshot("2848-real-user-seed-savanna-after-features-and-light");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var w=p.level();for(var at:plants){var side=at.east();var old=w.getBlockState(side);w.setBlock(side,Blocks.GLASS.defaultBlockState(),3);w.setBlock(side,old,3);check(w.getBlockState(at).is(TobaccoPlants.CROP),"Native neighbor updates keep lit natural tobacco");}s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");});c.waitTicks(60);world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();check(w.isDarkOutside(),"Actual world reached night");for(var at:plants)check(w.getBlockState(at).is(TobaccoPlants.CROP),"All scanned mature plants persist after updates and night");});c.takeScreenshot("2848-natural-tobacco-persists-through-night-and-updates");save=world.getWorldSave();
        }finally{Tobacco2848Probe.active=false;}
        try(var reopened=save.open()){reopened.getConnection().waitForChunksRender();reopened.getServer().runOnServer(s->{var w=reopened.getConnection().getServerPlayer().level();for(var at:plants)check(w.getBlockState(at).is(TobaccoPlants.CROP),"Actual disk reopen retains all scanned tobacco");});c.takeScreenshot("2848-natural-user-seed-crops-after-real-disk-reopen");}
        if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        try{var root=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(root.resolve("AGENTS.md")))root=root.getParent();java.nio.file.Files.writeString(root.resolve("reports/revision2848-"+(Boolean.getBoolean("primitive.graphicsEnhanced")?"iris":"native")+"-plants.json"),new com.google.gson.Gson().toJson(plants.stream().map(p->List.of(p.getX(),p.getY(),p.getZ())).toList()));}catch(java.io.IOException e){throw new RuntimeException(e);}
        Revision2848Proof.write();dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("TOBACCO2848_CLIENT_OK actualUnlitFeatures=true naturalPlants={} nativeNeighborUpdates=true nightPersistence=true realDiskReopen=true",plants.size());
    }
}
