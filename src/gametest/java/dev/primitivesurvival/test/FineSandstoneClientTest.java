package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.phys.Vec3;

/** Natural, sky-exposed patches in native Normal chunks, then actual disk reopen. */
public final class FineSandstoneClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static List<BlockPos> find(ServerLevel w){
        var fine=Geology.rules().stream().filter(r->r.id().endsWith("fine_sandstone")).findFirst().orElseThrow();
        var found=new ArrayList<BlockPos>();var seen=new HashSet<BlockPos>();var generator=w.getChunkSource().getGenerator();var random=w.getChunkSource().randomState();int eligible=0;
        outer:for(int ring=0;ring<=80;ring++)for(int cx=-ring;cx<=ring;cx++)for(int cz=-ring;cz<=ring;cz++){
            if(Math.max(Math.abs(cx),Math.abs(cz))!=ring)continue;
            for(int sx=0;sx<2;sx++)for(int sz=0;sz<2;sz++)for(var crop:GeologyPlan.outcrops(w.getSeed(),cx*32+sx*16,cz*32+sz*16,List.of(fine),0)){
                int x=crop.x(),z=crop.z();int y=generator.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,w,random)-1;
                if(y<generator.getSeaLevel()||!GeologyPlan.oreHost(fine.id(),GeologyPlan.column(w.getSeed(),x,z,Volcanoes.settings()).at(y)))continue;
                var at=new BlockPos(x,y,z);if(!seen.add(at))continue;eligible++;w.getChunkAt(at);
                if(w.getBlockState(at).is(Geology.ORES.get("fine_sandstone"))&&w.isEmptyBlock(at.above())&&w.canSeeSky(at.above())){
                    check(w.getHeight(Heightmap.Types.OCEAN_FLOOR,x,z)==y+1,"Natural exposure preserves native terrain height");found.add(at);
                    if(found.size()==6)break outer;
                }
            }
        }
        check(found.size()==6,"Six separate actual sky-exposed patches per seed; eligible="+eligible+" found="+found);
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_FINE_SANDSTONE270 seed={} eligible={} actualNaturalSites={} sites={}",w.getSeed(),eligible,found.size(),found);return found;
    }
    @Override public void runTest(ClientGameTestContext c){
        for(long seed:new long[]{42,2632026,-314159}){
            TestWorldSave save;var sites=new ArrayList<BlockPos>();
            try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Fine sandstone270 seed"+seed);ui.setAllowCommands(true);}).create()){
                save=world.getWorldSave();world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.level().getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Native Normal generator");sites.addAll(find(p.level()));var at=sites.getFirst();p.setGameMode(GameType.SPECTATOR);p.teleportTo(at.getX()+.5,at.getY()+4,at.getZ()+5.5);});c.waitTicks(25);
                float[] look=new float[2];c.runOnClient(mc->{var d=Vec3.atCenterOf(sites.getFirst()).subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(look[0],look[1]);c.waitTicks(6);c.takeScreenshot("natural-fine-sandstone-seed"+seed);
            }
            try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();for(var at:sites)check(w.getBlockState(at).is(Geology.ORES.get("fine_sandstone")),"Natural fine sandstone survives disk save/reopen");});}
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_FINE_SANDSTONE270_OK seeds=3 naturalSites=18 nativeTerrain=true sandstoneHost=true skyExposed=true diskReopen=true");
    }
}
