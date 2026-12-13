package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.*;
import java.util.*;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.phys.Vec3;

/** Real Normal generation in two seeds, ocean/river/coast habitats and actual disk persistence. */
public final class BlackSandWorldgen272ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static BlockPos bed(ServerLevel w,int x,int z){var at=new BlockPos(x,w.getHeight(Heightmap.Types.OCEAN_FLOOR,x,z)-1,z);if(w.getBlockState(at).is(BlockTags.ICE)||w.getBlockState(at).is(Blocks.SNOW_BLOCK)&&w.getBlockState(at.below()).is(BlockTags.ICE))while(at.getY()>w.getMinY()&&(w.getBlockState(at).is(BlockTags.ICE)||w.getBlockState(at).is(Blocks.SNOW_BLOCK)||w.getFluidState(at).is(FluidTags.WATER)))at=at.below();return at;}
    private static BlockPos find(ServerLevel w,String kind){
        Predicate<Holder<Biome>> predicate=switch(kind){case "beach"->b->b.is(BiomeTags.IS_BEACH);case "river"->b->b.is(BiomeTags.IS_RIVER);default->b->b.is(Biomes.WARM_OCEAN)||b.is(Biomes.LUKEWARM_OCEAN)||b.is(Biomes.DEEP_LUKEWARM_OCEAN);};
        var found=w.findClosestBiome3d(predicate,new BlockPos(0,w.getSeaLevel(),0),8192,32,64);check(found!=null,"Actual native Normal "+kind+" habitat exists");var centre=found.getFirst();int cx0=centre.getX()>>4,cz0=centre.getZ()>>4,chunks=0,sand=0,black=0;var sites=new ArrayList<BlockPos>();
        PrimitiveSurvival.LOGGER.info("BLACK273_NATURAL_SEARCH seed={} habitat={} centre={}",w.getSeed(),kind,centre);
        for(int ring=0;ring<=4;ring++){
            for(int dx=-ring;dx<=ring;dx++)for(int dz=-ring;dz<=ring;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=ring)continue;int cx=cx0+dx,cz=cz0+dz;
                if(!BlackSandPlan.anyRegion(w.getSeed(),cx*16,cz*16,3))continue;
                w.getChunk(cx,cz);chunks++;
                for(int x=cx*16;x<cx*16+16;x++)for(int z=cz*16;z<cz*16+16;z++){
                    var at=bed(w,x,z);var state=w.getBlockState(at);if(state.is(Blocks.SAND))sand++;
                    if(state.is(BlackSand.BLOCK)){check(habitat(w,at),"Every actual natural black-sand column belongs to a coastal/river habitat");black++;var biome=w.getBiome(at.atY(Math.max(at.getY(),w.getSeaLevel())));if(kind.equals("beach")?biome.is(BiomeTags.IS_BEACH):kind.equals("river")?biome.is(BiomeTags.IS_RIVER):biome.is(BiomeTags.IS_OCEAN)){if(kind.equals("beach")?w.getFluidState(at.above()).isEmpty():w.getFluidState(at.above()).is(FluidTags.WATER))sites.add(at);}}
                }
            }
            if(!sites.isEmpty())break;
        }
        check(!sites.isEmpty(),"Natural black sand exists around "+kind+"; chunks="+chunks+" sand="+sand);
        var chosen=sites.stream().filter(at->kind.equals("beach")?w.getFluidState(at.above()).isEmpty():w.getFluidState(at.above()).is(FluidTags.WATER)).findFirst().orElse(sites.getFirst());
        check(kind.equals("beach")?w.getFluidState(chosen.above()).isEmpty():w.getFluidState(chosen.above()).is(FluidTags.WATER),"The selected beach is dry; actual river/ocean samples are submerged beds");
        check(w.getBlockState(chosen).is(BlackSand.BLOCK),"Only naturally generated blocks are selected; the test never places sand");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_BLACK273_NATURAL seed={} habitat={} chunks={} exposedSand={} black={} site={} submerged={} biome={}",w.getSeed(),kind,chunks,sand,black,chosen,w.getFluidState(chosen.above()).is(FluidTags.WATER),w.getBiome(chosen).unwrapKey());return chosen;
    }
    private static boolean habitat(ServerLevel w,BlockPos at){return BlackSand.habitat(w,at);}
    @Override public void runTest(ClientGameTestContext c){
        for(long seed:new long[]{42,2632026}){
            TestWorldSave save;var sites=new ArrayList<BlockPos>();
            try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Natural black sand273 seed"+seed);ui.setAllowCommands(true);}).create()){
                save=world.getWorldSave();world.getConnection().waitForChunksRender();
                for(String kind:List.of("beach","river","ocean")){
                    world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.level().getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Unchanged native Normal generator and caves");var at=find(p.level(),kind);sites.add(at);p.setGameMode(GameType.SPECTATOR);p.teleportTo(at.getX()+.5,at.getY()+3,at.getZ()+4.5);});c.waitTicks(20);float[] look=new float[2];var at=sites.getLast();c.runOnClient(mc->{var d=Vec3.atCenterOf(at).subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(look[0],look[1]);c.waitTicks(5);c.takeScreenshot("natural-black-sand-"+kind+"-seed"+seed);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(at.getX()+.5,Math.max(at.getY(),p.level().getSeaLevel())+24,at.getZ()+.5);});c.getInput().lookAt(0,90);c.waitTicks(20);c.takeScreenshot("irregular-shore-wide-"+kind+"-seed"+seed);
                }
            }
            try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();for(var at:sites)check(w.getBlockState(at).is(BlackSand.BLOCK),"Actual natural black sand survives disk reopen");});}
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_BLACK273_WORLDGEN_OK nativeNormal=true seeds=2 habitats=beachRiverOcean naturalSites=6 noFixtureSandPlacement=true diskReopens=2");
    }
}
