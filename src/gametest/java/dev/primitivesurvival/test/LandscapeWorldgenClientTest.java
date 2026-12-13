package dev.primitivesurvival.test;
import dev.primitivesurvival.world.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Real normal-preset worlds, not synthetic height maps or hand-placed volcanic displays. */
public final class LandscapeWorldgenClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private record Candidate(int x,int z,int height,VolcanicPlan.Type type){}
    private static List<Candidate> candidates(ServerLevel level,long seed){
        var list=new ArrayList<Candidate>();var generator=level.getChunkSource().getGenerator();var state=level.getChunkSource().randomState();var biomes=generator.getBiomeSource().createUncachedResolver(state);var seen=new HashSet<String>();
        for(int rx=-36;rx<=36;rx++)for(int rz=-36;rz<=36;rz++){
            var zone=VolcanicPlan.zone(seed,rx*768+384,rz*768+384,Volcanoes.settings());if(zone.type()==VolcanicPlan.Type.NONE)continue;
            Candidate best=null;
            for(int dx=-96;dx<=96;dx+=48)for(int dz=-96;dz<=96;dz+=48){
                int x=(zone.centerX()+dx)&~15,z=(zone.centerZ()+dz)&~15;x+=8;z+=8;
                int height=generator.getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,level,state);
                if(height<118)continue;var biome=biomes.getNoiseBiome(x>>2,height>>2,z>>2);
                String name=biome.unwrapKey().orElseThrow().identifier().getPath();if(!name.contains("peaks")&&!name.contains("stony")&&!name.contains("windswept"))continue;
                if(best==null||height>best.height)best=new Candidate(x,z,height,zone.type());
            }
            if(best!=null&&seen.add(zone.centerX()+":"+zone.centerZ()))list.add(best);
        }
        list.sort(Comparator.comparingInt(Candidate::height).reversed());return list;
    }
    @Override public void runTest(ClientGameTestContext context){
        int totalLava=0,totalGeysers=0,totalSulfur=0;
        for(long seed:new long[]{2632026,42,-314159}){
            try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Volcanic natural generation "+seed);ui.setSeed(Long.toString(seed));ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setAllowCommands(true);}).create()){
                world.getConnection().waitForChunksRender();var scenic=new AtomicReference<BlockPos>();var details=new LinkedHashMap<String,BlockPos>();int[] result=new int[11];long started=System.nanoTime();
                world.getServer().runOnServer(server->{var level=world.getConnection().getServerPlayer().level();int attempted=0;int[] attempts=new int[2];var options=candidates(level,seed);
                    for(var c:options){int type=c.type==VolcanicPlan.Type.ACTIVE?0:1;if(result[type]>=3||attempts[type]>=40)continue;attempts[type]++;attempted++;
                        // Load the center plus neighbors before inspecting actual existing terrain eligibility.
                        int cx=c.x>>4,cz=c.z>>4;for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.getChunk(cx+x,cz+z);
                        var center=Volcanoes.surface(level,c.x,c.z);var zone=VolcanicPlan.zone(seed,c.x,c.z,Volcanoes.settings());
                        if(VolcanicPlan.eligible(zone,center.getY(),Volcanoes.exposure(level,c.x,c.z),Volcanoes.settings())==VolcanicPlan.Type.NONE)continue;
                        result[type]++;if(c.type==VolcanicPlan.Type.ACTIVE&&scenic.get()==null)scenic.set(center);if(c.type==VolcanicPlan.Type.DORMANT)details.putIfAbsent("dormant-volcanic-mountain",center);
                        var lava=new HashSet<BlockPos>();var sulfurWater=new HashSet<BlockPos>();
                        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
                            var chunk=level.getChunk(cx+x,cz+z);check(chunk.getAllStarts().isEmpty(),"Vanilla structure starts are absent in naturally generated chunks");result[6]++;
                            var planned=VolcanicPlan.zone(seed,(cx+x)*16+8,(cz+z)*16+8,Volcanoes.settings());
                            if(planned.type()==VolcanicPlan.Type.ACTIVE&&VolcanicPlan.decorate(seed,cx+x,cz+z,planned.type(),Volcanoes.settings())){String ornament=VolcanicPlan.ornament(seed,cx+x,cz+z,planned.type());result[ornament.equals("lava")?7:ornament.equals("geyser")?8:9]++;var ground=Volcanoes.surface(level,(cx+x)*16+8,(cz+z)*16+8);if(ornament.equals("geyser")&&VolcanicPlan.eligible(planned,ground.getY(),Volcanoes.exposure(level,ground.getX(),ground.getZ()),Volcanoes.settings())==VolcanicPlan.Type.ACTIVE)result[10]++;}
                            for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
                                int xx=(cx+x)*16+dx,zz=(cz+z)*16+dz;int height=level.getHeight(Heightmap.Types.WORLD_SURFACE,xx,zz);
                                for(int y=height-1;y>=height-3;y--){var at=new BlockPos(xx,y,zz);var block=level.getBlockState(at);
                                    if(block.is(Volcanoes.STATIC_LAVA)){check(c.type==VolcanicPlan.Type.ACTIVE,"Dormant decoration never creates lava");check(block.getFluidState().isEmpty(),"Generated lava is non-flowing");lava.add(at);details.putIfAbsent("contained-static-lava-lake",at);}
                                    if(block.is(Volcanoes.GEYSER)){result[3]++;details.putIfAbsent("geothermal-steam-vent",at);}
                                    if(block.is(Blocks.WATER)&&level.getBlockState(at.below()).is(Blocks.SULFUR)){sulfurWater.add(at);details.putIfAbsent("sulfur-thermal-pool",at);}
                                    if(block.is(Geology.ROCKS.get("basalt"))||block.is(Geology.ROCKS.get("obsidian"))||block.is(Blocks.SULFUR))result[5]++;
                                }
                            }
                        }
                        result[2]+=groups(lava);result[4]+=groups(sulfurWater);
                    }
                    check(result[0]>0&&result[1]>0,"Each seed has eligible active and dormant existing mountain terrain");check(result[5]>100,"Real landscape has visibly exposed volcanic rock");
                    // Reapply the actual geology feature to generated cave/fluid snapshots for all three seeds.
                    var origin=world.getConnection().getServerPlayer().blockPosition();var chunk=level.getChunkAt(origin);var protectedCells=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
                    for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=-59;y<80;y++){var at=new BlockPos(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z);var s=chunk.getBlockState(at);if(s.isAir()||!s.getFluidState().isEmpty())protectedCells.put(at,s);}
                    new Geology.GeologyFeature().place(level,level.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(seed),origin);
                    protectedCells.forEach((at,s)->check(level.getBlockState(at).equals(s),"Natural cave air/water/lava are exactly preserved"));
                    System.out.printf("VOLCANIC_NATURAL seed=%d activeSites=%d dormantSites=%d lavaPools=%d geysers=%d sulfurPools=%d rockCells=%d scannedChunks=%d protectedCaveFluidCells=%d attempted=%d millis=%.2f scenic=%s%n",seed,result[0],result[1],result[2],result[3],result[4],result[5],result[6],protectedCells.size(),attempted,(System.nanoTime()-started)/1_000_000.0,scenic.get());
                    System.out.printf("VOLCANIC_PLANNED seed=%d lava=%d geysers=%d sulfur=%d eligibleGeyserCenters=%d%n",seed,result[7],result[8],result[9],result[10]);
                    var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SPECTATOR);var at=scenic.get();var cameraGround=Volcanoes.surface(level,at.getX()+24,at.getZ()+24);p.teleportTo(at.getX()+24.5,Math.max(at.getY(),cameraGround.getY())+24,at.getZ()+24.5);
                });
                totalLava+=result[2];totalGeysers+=result[3];totalSulfur+=result[4];
                context.waitFor(c->c.player.blockPosition().distSqr(scenic.get())<12000&&c.level.getBlockState(scenic.get()).isSolid());world.getConnection().waitForChunksRender();context.waitTicks(20);context.getInput().lookAt(scenic.get());context.waitTicks(3);context.runOnClient(c->check(c.level.getBlockState(c.player.blockPosition()).isAir(),"Landscape camera is above the actual nearby terrain"));context.takeScreenshot("natural-active-volcanic-mountain-seed-"+seed);
                for(var detail:details.entrySet()){
                    var target=detail.getValue();world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var ground=Volcanoes.surface(p.level(),target.getX()+7,target.getZ()+7);p.teleportTo(target.getX()+7.5,Math.max(target.getY(),ground.getY())+6,target.getZ()+7.5);});
                    context.waitFor(c->c.player.blockPosition().distSqr(target)<2500&&!c.level.getBlockState(target).isAir());world.getConnection().waitForChunksRender();context.waitTicks(30);context.getInput().lookAt(target);context.waitTicks(3);context.takeScreenshot("natural-"+detail.getKey()+"-seed-"+seed);
                }
            }
        }
        check(totalLava>0&&totalGeysers>0&&totalSulfur>0,"All three active volcanic ornaments actually generate across natural seeds");
        System.out.printf("VOLCANIC_ORNAMENT_TOTAL lavaPools=%d geysers=%d sulfurPools=%d%n",totalLava,totalGeysers,totalSulfur);
    }
    private static int groups(Set<BlockPos> input){var cells=new HashSet<>(input);int groups=0;var queue=new ArrayDeque<BlockPos>();while(!cells.isEmpty()){var first=cells.iterator().next();cells.remove(first);queue.add(first);groups++;while(!queue.isEmpty()){var at=queue.remove();for(var d:Direction.Plane.HORIZONTAL){var next=at.relative(d);if(cells.remove(next))queue.add(next);}}}return groups;}
}
