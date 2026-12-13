package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.phys.Vec3;

/** Native new-chunk land exposures: no test-placed ore, plus a real save/reopen. */
public final class SurfaceOreClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static String id(ServerLevel w,BlockPos p){return BuiltInRegistries.BLOCK.getKey(w.getBlockState(p).getBlock()).toString();}
    static BlockPos surface(ServerLevel w,GeologyPlan.Ore rule){
        var generator=w.getChunkSource().getGenerator();var random=w.getChunkSource().randomState();int eligible=0;var missed=new LinkedHashMap<String,Integer>();
        for(int ring=0;ring<=384;ring++)for(int cx=-ring;cx<=ring;cx++)for(int cz=-ring;cz<=ring;cz++){
            if(Math.max(Math.abs(cx),Math.abs(cz))!=ring)continue;
            // A candidate can be in either half of its 32-block cell.
            for(int sx=0;sx<2;sx++)for(int sz=0;sz<2;sz++)
                for(var crop:GeologyPlan.outcrops(w.getSeed(),cx*32+sx*16,cz*32+sz*16,List.of(rule),0)){
                    int x=crop.x(),z=crop.z();int y=generator.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,w,random)-1;
                    if(y<generator.getSeaLevel()||!GeologyPlan.oreHost(rule.id(),GeologyPlan.column(w.getSeed(),x,z,Volcanoes.settings()).at(y)))continue;
                    eligible++;var p=new BlockPos(x,y,z);w.getChunkAt(p);missed.merge(id(w,p),1,Integer::sum);
                    if(id(w,p).equals(rule.id())&&w.isEmptyBlock(p.above())&&w.canSeeSky(p.above())){
                        int host=GeologyPlan.column(w.getSeed(),x,z,Volcanoes.settings()).at(y);
                        if(w.getBlockState(p).hasProperty(Geology.ORE_HOST))check(w.getBlockState(p).getValue(Geology.ORE_HOST)==host,"Natural surface ore records its actual host");
                        check(w.getHeight(Heightmap.Types.OCEAN_FLOOR,x,z)==y+1,"Exposure preserves native terrain height");
                        return p;
                    }
                }
        }
        throw new AssertionError("No natural sky-exposed land ore: "+rule.id()+" eligible="+eligible+" actual="+missed);
    }
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        check(!FabricLoader.getInstance().isModLoaded("iris"),"Run the worldwide scanner without -Pgraphics; use -PsurfaceOreClientTest=render for graphics");
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        long seed=Long.getLong("primitive.brewingSeed",42L);TestWorldSave save;var found=new LinkedHashMap<String,BlockPos>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Natural surface minerals0.10.5");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();
            for(var rule:Geology.rules())if(rule.surfaceRarity()>0){
                world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();check(w.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Infinite native Normal generator");
                    var at=surface(w,rule);found.put(rule.id(),at);PrimitiveSurvival.LOGGER.info("PRIMITIVE_SURFACE_ORE seed={} id={} pos={} sky=true nativeHeight=true host={}",seed,rule.id(),at,w.getBlockState(at));
                });c.waitTicks(5);
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();
                check(found.size()==17&&!found.containsKey("minecraft:diamond_ore"),"All17 surface resource species remain exposed; kimberlite is underground only");
                var salt=Geology.rules().stream().filter(r->r.id().endsWith("halite_ore")).findFirst().orElseThrow();var at=found.get(salt.id());
                var basin=GeologyPlan.veins(seed,at.getX()&~15,at.getZ()&~15,List.of(salt)).stream().filter(v->v.contains(at.getX(),(int)v.ay(),at.getZ())).findFirst().orElseThrow();
                int saltBlocks=0,saltChunks=0;var cursor=new BlockPos.MutableBlockPos();
                for(int i=2;i<=14;i+=2){double t=i/16.0;int x=(int)Math.round(basin.ax()+(basin.bx()-basin.ax())*t),z=(int)Math.round(basin.az()+(basin.bz()-basin.az())*t);var chunk=w.getChunk(x>>4,z>>4);int count=0;
                    for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int y=(int)basin.ay()-18;y<=(int)basin.ay()+18;y++){cursor.set((x&~15)+dx,y,(z&~15)+dz);if(id(w,cursor).equals(salt.id()))count++;}
                    saltBlocks+=count;if(count>0)saltChunks++;
                }
                check(saltBlocks>512&&saltChunks>=4,"Actual regional salt lens contains hundreds of blocks across separated chunks");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_GIANT_SALT seed={} length={} width={} thickness={} sampledBlocks={} sampledChunks={}",seed,salt.length(),salt.radius()*2,salt.verticalRadius()*2,saltBlocks,saltChunks);
                p.setGameMode(GameType.SPECTATOR);
            });
            for(String name:List.of("primitive_survival:halite_ore","primitive_survival:cassiterite_ore")){
                var at=found.get(name);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(at.getX()+.5,at.getY()+4,at.getZ()+5.5);});c.waitTicks(16);aim(c,Vec3.atCenterOf(at));c.takeScreenshot("natural-surface-"+name.replace(':','-')+"-seed-"+seed);
            }
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();for(var entry:found.entrySet())check(id(w,entry.getValue()).equals(entry.getKey()),"Actual save/reopen preserves natural outcrop "+entry.getKey());});
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_SURFACE_ORES_CLIENT_OK seed={} naturalSpecies=17 kimberliteUndergroundOnly=true giantRegionalSalt=true terrainHeightPreserved=true saveReopen=true",seed);
        }
    }
}
