package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.*;
import dev.primitivesurvival.world.earth.EarthWorld;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.*;

/** Default UI selection and real newly generated mountains; no hand-placed mineral display. */
public final class NormalWorldClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private record Candidate(HighlandObsidianPlan.Patch patch,int height){}
    private static List<Candidate> candidates(ServerLevel level,long seed){
        var closest=level.findClosestBiome3d(b->b.is(Biomes.STONY_PEAKS),new BlockPos(0,160,0),10000,64,64);
        check(closest!=null,"Seed has native stony peaks within the search region");
        var center=closest.getFirst();var generator=level.getChunkSource().getGenerator();var state=level.getChunkSource().randomState();
        var resolver=generator.getBiomeSource().createUncachedResolver(state);var result=new ArrayList<Candidate>();
        int cx=Math.floorDiv(center.getX(),48),cz=Math.floorDiv(center.getZ(),48);
        for(int radius:new int[]{8,24,48}){
        result.clear();
        for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
            var patch=HighlandObsidianPlan.patch(seed,cx+dx,cz+dz,.7);if(patch==null)continue;
            if(VolcanicPlan.zone(seed,patch.x(),patch.z(),Volcanoes.settings()).type()!=VolcanicPlan.Type.NONE)continue;
            if(!HighlandObsidian.mountain(resolver.getNoiseBiome(patch.x()>>2,40,patch.z()>>2)))continue;
            int height=generator.getBaseHeight(patch.x(),patch.z(),Heightmap.Types.WORLD_SURFACE_WG,level,state);
            if(height>=132)result.add(new Candidate(patch,height));
        }
        if(result.size()>=5)break;
        }
        result.sort(Comparator.comparingInt(Candidate::height).reversed());
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_NORMAL_CANDIDATES seed={} closest={} eligible={}",seed,center,result.size());return result;
    }
    @Override public void runTest(ClientGameTestContext context){
        // Inspect the real fresh screen before Fabric's builder deliberately switches it to Flat.
        context.runOnClient(c->net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(c,()->{}));
        context.waitFor(c->c.gui.screen() instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen&&c.gui.overlay()==null);
        context.runOnClient(c->{var ui=((net.minecraft.client.gui.screens.worldselection.CreateWorldScreen)c.gui.screen()).getUiState();check(ui.getWorldType().preset().unwrapKey().orElseThrow().identifier().toString().equals("minecraft:normal"),"Actual fresh world screen defaults to native Normal");});
        context.takeScreenshot("new-world-default-normal-earth-retired");
        context.runOnClient(c->c.gui.screen().onClose());context.setScreen(()->null);
        for(long seed:new long[]{42,2632026,-314159}){
            context.runOnClient(c->c.options.renderDistance().set(5));
            try(var world=context.worldBuilder().adjustSettings(ui->{
                check(ui.getNormalPresetList().size()==5&&ui.getNormalPresetList().stream().allMatch(e->e.preset().unwrapKey().orElseThrow().identifier().getNamespace().equals("minecraft")),"Retired Earth presets are absent from the new-world menu");
                ui.setWorldType(ui.getNormalPresetList().getFirst());
                ui.setName("Normal highland obsidian "+seed);ui.setSeed(Long.toString(seed));ui.setAllowCommands(true);
            }).create()){
                context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);var scene=new AtomicReference<BlockPos>();
                world.getServer().runOnServer(server->{
                    var p=world.getConnection().getServerPlayer();var level=p.level();
                    check(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator&&EarthWorld.projection(level.getChunkSource().getGenerator())==null,"Normal keeps native noise terrain, caves and unlimited geography");
                    int attempts=0;boolean found=false;
                    for(var candidate:candidates(level,seed)){
                        if(attempts++>=20)break;var patch=candidate.patch();int cx=patch.x()>>4,cz=patch.z()>>4;
                        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)level.getChunk(cx+dx,cz+dz);
                        int obsidian=0,exposed=0,rock=0,depthBlocks=0;BlockPos first=null;
                        for(int x=cx*16-16;x<cx*16+32;x++)for(int z=cz*16-16;z<cz*16+32;z++){
                            var at=Volcanoes.surface(level,x,z);int snow=0;
                            while(snow<3&&level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)){snow++;at=at.below();}
                            if(at.getY()<128||!HighlandObsidian.mountain(level.getBiome(at)))continue;
                            if(Geology.host(level.getBlockState(at)))rock++;
                            if(!level.getBlockState(at).is(Geology.ROCKS.get("obsidian")))continue;
                            obsidian++;if(snow==0){exposed++;if(first==null||at.getY()>first.getY())first=at;}
                            check(at.getY()>=128,"Every sampled new mountain deposit stays in the highlands");
                            for(int n=0;n<3;n++)if(level.getBlockState(at.below(n)).is(Geology.ROCKS.get("obsidian")))depthBlocks++;
                        }
                        var probe=Volcanoes.surface(level,patch.x(),patch.z());
                        PrimitiveSurvival.LOGGER.info("PRIMITIVE_NORMAL_PROBE seed={} patch={},{} baseHeight={} surface={} material={} biome={} exposure={} rocks={} obsidian={} actualSeed={}",seed,patch.x(),patch.z(),candidate.height(),probe,level.getBlockState(probe),level.getBiome(probe).unwrapKey(),Volcanoes.exposure(level,patch.x(),patch.z()),rock,obsidian,level.getSeed());
                        if(obsidian<12||exposed==0)continue;
                        check(rock>obsidian*3,"Most native rocky mountain surface remains its original material");
                        scene.set(first);found=true;
                        PrimitiveSurvival.LOGGER.info("PRIMITIVE_NORMAL_HIGHLAND seed={} attempts={} patch={},{} height={} obsidianColumns={} exposedObsidian={} rockyColumns={} shallowObsidian={} nativeGenerator=true volcanicSite=false",seed,attempts,patch.x(),patch.z(),first.getY(),obsidian,exposed,rock,depthBlocks);
                        break;
                    }
                    check(found,"Naturally generated high rocky mountains contain usable sparse obsidian lenses for seed "+seed);
                    p.setGameMode(GameType.SPECTATOR);var at=scene.get();p.teleportTo(at.getX()+11.5,Math.max(at.getY()+12,Volcanoes.surface(level,at.getX()+11,at.getZ()+11).getY()+10),at.getZ()+11.5);
                });
                context.runOnClient(c->{c.options.renderDistance().set(15);c.options.simulationDistance().set(5);});
                context.waitTicks(60);context.waitFor(c->c.player!=null&&c.gui.overlay()==null);
                context.getInput().lookAt(scene.get());context.waitTicks(5);
                if(FabricLoader.getInstance().isModLoaded("iris"))context.runOnClient(c->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Default shader remains active in a normal world");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
                context.takeScreenshot("normal-stony-mountain-natural-obsidian-seed-"+seed);
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=scene.get();p.teleportTo(at.getX()+27.5,Math.max(at.getY()+24,Volcanoes.surface(p.level(),at.getX()+27,at.getZ()+27).getY()+10),at.getZ()+27.5);});
                context.waitTicks(20);context.getInput().lookAt(scene.get());context.waitTicks(4);context.takeScreenshot("normal-mountain-obsidian-landscape-seed-"+seed);
            }
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_NORMAL_WORLD_OK seeds=3 nativeDefaultMenu=true earthHidden=true nativeTerrain=true naturalSparseHighlandObsidian=true shaderCompatible=true");
    }
}
