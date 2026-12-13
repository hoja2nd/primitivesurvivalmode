package dev.primitivesurvival.test;

import com.exoticworlds.api.v1.ExoticWorldsApi;
import com.exoticworlds.api.v1.ExoticWorldsClientApi;
import com.exoticworlds.api.v1.gen.GenerationProbe;
import com.thedeathlycow.novoatlas.impl.gen.chunk.ImageBasedChunkGenerator;
import dev.primitivesurvival.world.Geology;
import dev.primitivesurvival.world.Volcanoes;
import dev.primitivesurvival.world.VolcanicPlan;
import dev.primitivesurvival.world.earth.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Actual upstream engines, geography assets, generated chunks and a connected client. */
public final class EarthWorldClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context) {
        boolean prototype=Boolean.getBoolean("primitive.earthPrototype");
        boolean legacy=Boolean.getBoolean("primitive.earthLegacy");
        String preset=prototype?"earth_test":legacy?"earth":"earth_small";
        var map=prototype?EarthProjection.TEST:legacy?EarthProjection.LEGACY:EarthProjection.EARTH;
        for(long seed:System.getProperty("primitive.earthSeed")==null?new long[]{2632026,42,-314159}:new long[]{Long.getLong("primitive.earthSeed")}) {
            TestWorldSave saved;
            var crossings=new ArrayList<Entity>();
            long started=System.nanoTime();
            try(var world=context.worldBuilder().adjustSettings(ui->{
                ui.setName("Earth integration "+preset+" seed "+seed);ui.setSeed(Long.toString(seed));ui.setAllowCommands(true);
                // Retired presets are absent from the product menu; this explicit compatibility test may still load one.
                ui.setWorldType(new net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry(ui.getSettings().worldgenLoadContext().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.WORLD_PRESET,net.minecraft.resources.Identifier.parse("primitive_survival:"+preset)))));
            }).create()) {
                saved=world.getWorldSave();
                world.getConnection().waitForChunksRender();var camera=new AtomicReference<BlockPos>();
                var cherryScene=new AtomicReference<BlockPos>();var lavaScene=new AtomicReference<BlockPos>();
                world.getServer().runOnServer(server->{
                    var player=world.getConnection().getServerPlayer();var level=player.level();var generator=level.getChunkSource().getGenerator();
                    check(EarthWorld.projection(generator).equals(map),"Opt-in preset retained its original NovoAtlas generator");
                    var shape=ExoticWorldsApi.shapeOf(level).orElseThrow(()->new AssertionError("Earth shape was lost during creation"));
                    check(shape.loops(Direction.Axis.X)&&!shape.loops(Direction.Axis.Z),"Earth is a cylinder, not a torus");
                    check(shape.widthBlocks(Direction.Axis.X)==map.width(),"Persisted engine circumference matches the geographic map");
                    var unborn=EntityTypes.COW.create(level,EntitySpawnReason.CHUNK_GENERATION);unborn.setPos(-1784,100,-map.height()*.5-128);
                    check(unborn.getZ()==-map.height()*.5-128,"Temporary spawn candidates are never clamped into another generation region");
                    if(!legacy&&!prototype)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)level.getChunk(-112+dx,-136+dz);
                    var info=((ImageBasedChunkGenerator)generator).getMapInfo().value();
                    check(info.getHeightMapElevation(0,0)<63,"Gulf of Guinea origin is ocean");
                    var everest=map.toWorld(86.925,27.988);var sahara=map.toWorld(15,23);var amazon=map.toWorld(-64,-4);
                    check(info.getHeightMapElevation((int)everest.x(),(int)everest.z())>(legacy?170:130),"Himalayas have actual high relief");
                    var resolver=generator.getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
                    check(resolver.getNoiseBiome((int)sahara.x()>>2,20,(int)sahara.z()>>2).unwrapKey().orElseThrow().identifier().getPath().equals("desert"),"Sahara is desert at its real position");
                    String amazonCenter=resolver.getNoiseBiome((int)amazon.x()>>2,20,(int)amazon.z()>>2).unwrapKey().orElseThrow().identifier().getPath();
                    int tropical=0;for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)if(resolver.getNoiseBiome(((int)amazon.x()>>2)+dx,20,((int)amazon.z()>>2)+dz).unwrapKey().orElseThrow().identifier().getPath().contains("jungle"))tropical++;
                    check((amazonCenter.contains("jungle")||amazonCenter.equals("river"))&&tropical>=40,"Amazon has dominant tropical climate around its preserved river: "+amazonCenter+" jungle="+tropical);
                    for(int z=-map.height()/2+16;z<map.height()/2-16;z+=31) {
                        check(info.getHeightMapElevation(-map.width()/2,z)==info.getHeightMapElevation(map.width()/2,z),"Exact map height period");
                        check(Math.abs(info.getHeightMapElevation(-map.width()/2,z)-info.getHeightMapElevation(map.width()/2-1,z))<=2,"Pacific seam has no artificial height wall");
                    }
                    var west=level.getChunk(-map.width()/32,0);var wrapped=level.getChunk(map.width()/32,0);
                    check(west==wrapped,"Chunk requests across the east seam resolve to canonical west storage");
                    check(west.getAllStarts().isEmpty(),"No modern/vanilla structure starts in Earth chunks");
                    int x=(int)everest.x(),z=(int)everest.z();var chunk=level.getChunk(x>>4,z>>4);
                    var protectedCells=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();int caveAir=0,rocks=0;
                    for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int y=-59;y<60;y++) {
                        var at=new BlockPos(chunk.getPos().getMinBlockX()+dx,y,chunk.getPos().getMinBlockZ()+dz);var block=chunk.getBlockState(at);
                        if(block.isAir()||!block.getFluidState().isEmpty())protectedCells.put(at,block);
                        if(block.isAir())caveAir++;if(Geology.ROCKS.containsValue(block.getBlock()))rocks++;
                    }
                    check(caveAir>20,"Vanilla cave algorithms produce underground air in actual Earth terrain");
                    // A coherent geological province may legitimately contain only ordinary stone.
                    // Sample separate geographic regions instead of requiring rare rock in every chunk.
                    int regionalRocks=rocks,solidCore=0,coreCells=0;
                    for(double[] site:new double[][]{{127.5,37},{10,46},{-70,-20},{15,23},{-64,-4}}) {
                        var point=map.toWorld(site[0],site[1]);var sample=level.getChunk((int)point.x()>>4,(int)point.z()>>4);
                        for(int dx=0;dx<16;dx+=2)for(int dz=0;dz<16;dz+=2)for(int y=-40;y<40;y+=2) {
                            var block=sample.getBlockState(new BlockPos(sample.getPos().getMinBlockX()+dx,y,sample.getPos().getMinBlockZ()+dz));
                            if(Geology.ROCKS.containsValue(block.getBlock()))regionalRocks++;
                            if(block.isSolid())solidCore++;coreCells++;
                        }
                    }
                    check(regionalRocks>50,"Existing geology generates across multiple Earth regions");
                    check(solidCore>coreCells*.6,"Land has a continuous solid underground core, not floating islands");
                    if(!prototype&&!legacy){
                        var tokyo=map.toWorld(139.76,35.68);var osaka=map.toWorld(135.5,34.69);
                        check(info.getHeightMapElevation((int)tokyo.x(),(int)tokyo.z())<=80&&info.getHeightMapElevation((int)osaka.x(),(int)osaka.z())<=80,"Tokyo and Osaka remain actual lowlands");
                        if(seed==2632026){
                            findCherry:for(double lon=130;lon<=142;lon+=.25)for(double lat=32;lat<=41;lat+=.25){var pt=map.toWorld(lon,lat);int cx=(int)pt.x(),cz=(int)pt.z();
                                if(resolver.getNoiseBiome(cx>>2,20,cz>>2).unwrapKey().orElseThrow().identifier().getPath().equals("cherry_grove")){cherryScene.set(new BlockPos(cx,info.getHeightMapElevation(cx,cz),cz));break findCherry;}}
                            check(cherryScene.get()!=null,"Japan has native cherry grove biomes");int cherries=0;var place=cherryScene.get();
                            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){var sample=level.getChunk((place.getX()>>4)+dx,(place.getZ()>>4)+dz);
                                for(int xx=0;xx<16;xx++)for(int zz=0;zz<16;zz++){int px=sample.getPos().getMinBlockX()+xx,pz=sample.getPos().getMinBlockZ()+zz,top=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,px,pz);
                                    for(int yy=top-12;yy<=top;yy++)if(sample.getBlockState(new BlockPos(px,yy,pz)).is(Blocks.CHERRY_LOG)){cherries++;break;}}}
                            System.out.printf("EARTH_JAPAN tokyoY=%d osakaY=%d cherryLogColumns=%d grove=%s%n",info.getHeightMapElevation((int)tokyo.x(),(int)tokyo.z()),info.getHeightMapElevation((int)osaka.x(),(int)osaka.z()),cherries,cherryScene.get());
                            check(cherries>0,"Vanilla cherry trees actually grow in Japanese groves");
                        }
                        var korea=map.toWorld(128,37.7);int trees=0,iron=0,copper=0,exposedIron=0,exposedCopper=0;
                        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
                            var sample=level.getChunk(((int)korea.x()>>4)+dx,((int)korea.z()>>4)+dz);
                            for(int xx=0;xx<16;xx++)for(int zz=0;zz<16;zz++){
                                int px=sample.getPos().getMinBlockX()+xx,pz=sample.getPos().getMinBlockZ()+zz;
                                int top=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,px,pz);
                                for(int yy=top-12;yy<=top;yy++)if(sample.getBlockState(new BlockPos(px,yy,pz)).is(dev.primitivesurvival.world.Pines.LOG)){trees++;break;}
                                for(int yy=-40;yy<=90;yy++){
                                    var pos=new BlockPos(px,yy,pz);var block=sample.getBlockState(pos);boolean i=block.is(Geology.ORES.get("hematite_ore")),c=block.is(Blocks.COPPER_ORE);
                                    if(!i&&!c)continue;if(i)iron++;else copper++;
                                    boolean exposed=false;for(var direction:Direction.values())if(level.getBlockState(pos.relative(direction)).isAir()){exposed=true;break;}
                                    if(exposed){if(i)exposedIron++;else exposedCopper++;}
                                }
                            }
                        }
                        System.out.printf("EARTH_KOREA seed=%d chunks=25 pineTrees=%d hematite=%d copper=%d caveExposedIron=%d caveExposedCopper=%d%n",seed,trees,iron,copper,exposedIron,exposedCopper);
                        check(trees>=2,"Korean temperate woodland must contain naturally generated pines");
                        check(iron>100&&copper>100&&exposedIron>0&&exposedCopper>0,"Both geological ores must be discoverable on actual cave walls");
                        var reported=map.toWorld(-123.3,46.8);int shellSolid=0,shellCells=0;
                        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
                            var sample=level.getChunk(((int)reported.x()>>4)+dx,((int)reported.z()>>4)+dz);
                            for(int xx=0;xx<16;xx+=2)for(int zz=0;zz<16;zz+=2){int px=sample.getPos().getMinBlockX()+xx,pz=sample.getPos().getMinBlockZ()+zz,top=info.getHeightMapElevation(px,pz);
                                if(top<90)continue;
                                for(int depth=5;depth<=28;depth++){shellCells++;if(sample.getBlockState(new BlockPos(px,top-depth,pz)).isSolid())shellSolid++;}
                            }
                        }
                        System.out.printf("EARTH_REPORTED_MOUNTAIN seed=%d solidShell=%d/%d%n",seed,shellSolid,shellCells);
                        check(shellCells>1000&&shellSolid>shellCells*.85,"Reported mountain region retains a solid upper shell while native tunnels remain");
                    }
                    if(!prototype&&seed==2632026) {
                        int volcanicCrust=0,lava=0,vents=0,sulfur=0,activeSites=0,activeLavaSites=0,activeSulfurSites=0;
                        for(double[] site:new double[][]{{15,37.75},{138.73,35.36},{-155.6,19.5},{-155.29,19.42},{-16.75,65.03},{29.25,-1.52},{167.16,-77.53},{-98.62,19.02},{-75.32,4.9},{-78.436,-.677},{-78.341,-2.005},{-71.857,-15.787},{-71.4056,-16.2991},{-69.092,-18.42},{-67.73,-23.37}}) {
                            var point=map.toWorld(site[0],site[1]);int vx=(int)point.x(),vz=(int)point.z();
                            check(EarthWorld.volcanoZone(map,vx,vz).type()!=VolcanicPlan.Type.NONE,"GVP real volcano is a decoration candidate");
                            int beforeLava=lava,beforeSulfur=sulfur;
                            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++) {
                                var sample=level.getChunk((vx>>4)+dx,(vz>>4)+dz);
                                for(int xx=0;xx<16;xx++)for(int zz=0;zz<16;zz++) {
                                    int px=sample.getPos().getMinBlockX()+xx,pz=sample.getPos().getMinBlockZ()+zz;
                                    var top=Volcanoes.surface(level,px,pz);
                                    for(int yy=top.getY()-3;yy<=top.getY()+2;yy++) {
                                        var block=level.getBlockState(new BlockPos(px,yy,pz));
                                        if(block.is(Geology.ROCKS.get("basalt"))||block.is(Geology.ROCKS.get("obsidian")))volcanicCrust++;
                                        if(block.is(Volcanoes.STATIC_LAVA)){lava++;if(lavaScene.get()==null)lavaScene.set(new BlockPos(px,yy,pz));}
                                        if(block.is(Volcanoes.GEYSER))vents++;
                                        if(block.is(Blocks.SULFUR))sulfur++;
                                    }
                                }
                            }
                            boolean active=EarthWorld.volcanoZone(map,vx,vz).type()==VolcanicPlan.Type.ACTIVE&&info.getHeightMapElevation(vx,vz)>=110;
                            if(active){activeSites++;if(lava>beforeLava)activeLavaSites++;if(sulfur>beforeSulfur)activeSulfurSites++;}
                            System.out.printf("EARTH_VOLCANO_SITE lon=%.3f lat=%.3f activeHighland=%s lava=%d sulfur=%d%n",site[0],site[1],active,lava-beforeLava,sulfur-beforeSulfur);
                        }
                        check(EarthWorld.volcanoZone(map,0,0).type()==VolcanicPlan.Type.NONE,"Gulf of Guinea is not assigned a random volcano");
                        System.out.printf("EARTH_VOLCANO crust=%d lava=%d vents=%d sulfur=%d%n",volcanicCrust,lava,vents,sulfur);
                        check(volcanicCrust>50&&sulfur>0&&lava>0&&vents>0,"Real GVP sites receive volcanic crust, contained lava, geysers and sulfur");
                        if(!legacy){System.out.printf("EARTH_ACTIVE_COVERAGE eligible=%d lavaSites=%d sulfurSites=%d%n",activeSites,activeLavaSites,activeSulfurSites);check(activeSites>=5&&activeLavaSites>=activeSites*.7&&activeSulfurSites>=activeSites*.7,"Most eligible active highland sites have visible lava and sulfur");}
                        var lake=map.toWorld(33,-1);int lx=(int)lake.x(),lz=(int)lake.z();level.getChunk(lx>>4,lz>>4);
                        int water=0;for(int yy=60;yy<180;yy++)if(level.getFluidState(new BlockPos(lx,yy,lz)).is(net.minecraft.tags.FluidTags.WATER))water++;
                        check(water>=2,"Actual Victoria lake chunk contains inland water, not just a blue biome");
                    }
                    new Geology.GeologyFeature().place(level,generator,net.minecraft.util.RandomSource.create(seed),chunk.getPos().getWorldPosition());
                    protectedCells.forEach((at,block)->check(level.getBlockState(at).equals(block),"Geology preserves Earth cave air and fluids"));
                    GenerationProbe.withFold(level,()->check(generator.getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,level,level.getChunkSource().randomState())>(legacy?150:120),"Actual chunk generator follows image relief"));
                    player.setGameMode(GameType.SPECTATOR);player.teleportTo(map.width()/2+4.5,100,0.5);
                    check(Math.abs(player.getX())<=map.width()/2,"Server player teleport crosses the actual engine seam");
                    player.teleportTo(0,150,map.height());
                    EarthPoles.cross(player,map);
                    check(player.getZ()<map.height()/2,"Pole reflection does not create a false north/south torus");
                    for(var kind:List.of(EntityTypes.COW,EntityTypes.OAK_BOAT,EntityTypes.ARROW)) {
                        var entity=kind.create(level,EntitySpawnReason.COMMAND);check(entity!=null,"Seam entity created");
                        entity.setNoGravity(true);entity.setPos(map.width()/2.-1,260,4);level.addFreshEntity(entity);
                        entity.move(MoverType.SELF,new Vec3(6,0,0));
                        level.tickNonPassenger(entity); // The upstream engine folds nonplayers at tick tail.
                        check(entity.getX()<0&&entity.getX()>=-map.width()/2.,"Moving mob/boat/projectile crosses canonical seam: "+kind);
                        crossings.add(entity);
                    }
                    var cow=crossings.get(0);var boat=crossings.get(1);cow.startRiding(boat,true,true);
                    boat.setPos(-map.width()/2.+1,260,4);boat.move(MoverType.SELF,new Vec3(-6,0,0));
                    level.tickNonPassenger(boat);
                    check(boat.getX()>0,"Ridden boat crosses back through west boundary");
                    boat.positionRider(cow);
                    check(Math.abs(map.shortestDeltaX(boat.getX(),cow.getX()))<2&&cow.isPassenger(),"Mounted passenger stays with its boat");
                    boat.setPos(300,260,-map.height()*.5-4);boat.setDeltaMovement(0,0,-.25);EarthPoles.cross(boat,map);boat.positionRider(cow);
                    check(Math.abs(boat.getZ()-(-map.height()*.5+4))<.001&&boat.getDeltaMovement().z>0&&cow.isPassenger()&&Math.abs(map.shortestDeltaX(boat.getX(),cow.getX()))<2,"North-pole boat reflection preserves rider and reverses latitude velocity");
                    var arrow=crossings.get(2);arrow.setPos(100,260,map.height()*.5+7);arrow.setDeltaMovement(.1,0,.5);EarthPoles.cross(arrow,map);
                    check(Math.abs(arrow.getZ()-(map.height()*.5-7))<.001&&arrow.getDeltaMovement().z<0,"Projectile crosses the south pole with reflected motion");
                    player.getInventory().setItem(0,new ItemStack(Items.CLAY_BALL,7));
                    var at=map.toWorld(!legacy&&seed==42?-123.3:127.5,!legacy&&seed==42?46.8:37);int sx=(int)at.x(),sz=(int)at.z();
                    level.getChunk(sx>>4,sz>>4);int sy=Math.max(info.getHeightMapElevation(sx,sz),level.getHeight(Heightmap.Types.WORLD_SURFACE,sx,sz));
                    camera.set(new BlockPos(sx,sy,sz));player.teleportTo(sx+35.5,Math.min(310,sy+70),sz+35.5);
                    System.out.printf("EARTH_INTEGRATION preset=%s seed=%d circumference=%d caveAir=%d protected=%d customRocks=%d coreSolid=%d/%d everestHeight=%d cameraY=%d loadedChunks=%d%n",preset,seed,map.width(),caveAir,protectedCells.size(),regionalRocks,solidCore,coreCells,info.getHeightMapElevation(x,z),sy,level.getChunkSource().getLoadedChunksCount());
                });
                if(!legacy&&!prototype)world.getServer().runOnServer(server->{
                    var level=world.getConnection().getServerPlayer().level();
                    for(double[] site:new double[][]{{175.57,-39.28},{-16.783,65.033},{-78.436,-.677}}){
                        var target=map.toWorld(site[0],site[1]);int x=(int)target.x(),z=(int)target.z();
                        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)level.getChunk((x>>4)+dx,(z>>4)+dz);
                        int lava=0,sulfur=0;BlockPos visible=null;
                        for(int dx=-24;dx<=24;dx++)for(int dz=-24;dz<=24;dz++)if(dx*dx+dz*dz<=24*24){
                            int xx=x+dx,zz=z+dz;var at=new BlockPos(xx,level.getHeight(Heightmap.Types.WORLD_SURFACE,xx,zz)-1,zz);var top=level.getBlockState(at);
                            if(top.is(Volcanoes.STATIC_LAVA)){lava++;if(visible==null)visible=at;}
                            if(top.is(Blocks.SULFUR))sulfur++;
                        }
                        System.out.printf("EARTH_SUMMIT_CORE seed=%d lon=%.3f lat=%.3f exposedLava=%d exposedSulfur=%d%n",seed,site[0],site[1],lava,sulfur);
                        check(lava>=29&&sulfur>=12,"Real active volcano core itself has a visible lake and sulfur structure, not distant mountain decorations");
                        if(seed==2632026&&site[0]==175.57)lavaScene.set(visible);
                    }
                });
                context.waitTicks(20);world.getConnection().waitForChunksRender();
                var visibleTarget=new AtomicReference<BlockPos>();
                context.runOnClient(c->visibleTarget.set(ExoticWorldsClientApi.shapeOf(c.level).orElseThrow().nearestCopy(c.player.blockPosition(),camera.get())));
                context.getInput().lookAt(visibleTarget.get());context.waitTicks(3);
                context.runOnClient(c->{check(c.player.getXRot()>30,"Earth camera looks down toward nearby ground, not a distant canonical copy");check(c.level.getBlockState(c.player.blockPosition()).isAir(),"Earth camera is above ground");});
                context.takeScreenshot("earth-"+preset+"-seed-"+seed);
                if(!legacy&&seed==2632026)for(var scene:List.of(Map.entry("japan-native-cherry-grove",cherryScene.get()),Map.entry("active-volcano-lava-and-sulfur",lavaScene.get()))){
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var target=scene.getValue();boolean lava=scene.getKey().startsWith("active");p.teleportTo(target.getX()+(lava?2.5:18.5),target.getY()+(lava?24:35),target.getZ()+(lava?2.5:18.5));});
                    context.waitTicks(15);world.getConnection().waitForChunksRender();
                    context.runOnClient(c->visibleTarget.set(ExoticWorldsClientApi.shapeOf(c.level).orElseThrow().nearestCopy(c.player.blockPosition(),scene.getValue())));
                    context.getInput().lookAt(visibleTarget.get());context.waitTicks(3);
                    context.runOnClient(c->check(c.player.getXRot()>30,"Scenic camera looks down at the nearby longitude copy"));context.takeScreenshot(scene.getKey());
                }
                context.waitFor(c->dev.primitivesurvival.client.map.WorldMaps.ready()&&map.equals(dev.primitivesurvival.client.map.WorldMaps.projection()));
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_M);
                context.waitFor(c->c.gui.screen() instanceof dev.primitivesurvival.client.map.WorldMapScreen);context.waitTicks(3);
                context.runOnClient(c->{
                    var screen=(dev.primitivesurvival.client.map.WorldMapScreen)c.gui.screen();check(Math.abs(screen.centerX()-c.player.getX())<2&&Math.abs(screen.centerZ()-c.player.getZ())<2,"Earth map opens centered on the actual player");
                    var a=dev.primitivesurvival.client.map.WorldMaps.color(-map.width()/2.,0,true);
                    var b=dev.primitivesurvival.client.map.WorldMaps.color(map.width()/2.,0,true);
                    check(a==b&&a!=dev.primitivesurvival.map.MapTiles.UNKNOWN,"Earth atlas is loaded and continuous across longitude seam");
                    check(dev.primitivesurvival.client.map.WorldMaps.location(127.5/360*map.width(),-37./180*map.height()).contains("37.0"),"Map shows correct geographic coordinates");
                });
                context.takeScreenshot("earth-map-"+preset+"-seed-"+seed);
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_M);context.waitFor(c->c.gui.screen()==null);
                if(!prototype&&seed==2632026){
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SPECTATOR);p.teleportTo(p.level(),.5,260,-map.height()*.5+1.5,Set.of(),180,0,false);});
                    context.waitFor(c->c.player.getZ()<-map.height()*.5+3&&Math.abs(map.shortestDeltaX(c.player.getX(),.5))<2);
                    context.getInput().holdKey(com.mojang.blaze3d.platform.InputConstants.KEY_W);context.waitFor(c->Math.abs(map.shortestDeltaX(c.player.getX(),.5))>map.width()*.4);context.getInput().releaseKey(com.mojang.blaze3d.platform.InputConstants.KEY_W);
                    context.runOnClient(c->check(c.player.getZ()>-map.height()*.5&&Math.abs(net.minecraft.util.Mth.wrapDegrees(c.player.getYRot()))<5,"Holding forward crosses north pole, shifts longitude and turns toward south"));context.takeScreenshot("north-pole-continuous-forward-crossing");
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(p.level(),100.5,260,map.height()*.5-1.5,Set.of(),0,0,false);});
                    context.waitFor(c->c.player.getZ()>map.height()*.5-3&&Math.abs(map.shortestDeltaX(c.player.getX(),100.5))<2);
                    context.getInput().holdKey(com.mojang.blaze3d.platform.InputConstants.KEY_W);context.waitFor(c->Math.abs(map.shortestDeltaX(c.player.getX(),100.5))>map.width()*.4);context.getInput().releaseKey(com.mojang.blaze3d.platform.InputConstants.KEY_W);
                    context.runOnClient(c->check(c.player.getZ()<map.height()*.5&&Math.abs(Math.abs(net.minecraft.util.Mth.wrapDegrees(c.player.getYRot()))-180)<5,"Holding forward crosses south pole and turns toward north"));context.takeScreenshot("south-pole-continuous-forward-crossing");
                }
                context.runOnClient(c->check(c.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER)==0,"Game sound remains muted during Earth tests"));
            }
            if(seed==2632026)try(var reopened=saved.open()) {
                reopened.getServer().runOnServer(server->{
                    var player=reopened.getConnection().getServerPlayer();var level=player.level();
                    check(EarthWorld.projection(level.getChunkSource().getGenerator()).equals(map),"Earth generator persists after save/reload");
                    check(ExoticWorldsApi.shapeOf(level).orElseThrow().widthBlocks(Direction.Axis.X)==map.width(),"Fold geometry persists after save/reload");
                    check(player.getInventory().getItem(0).is(Items.CLAY_BALL)&&player.getInventory().getItem(0).getCount()==7,"Inventory survives Earth save/reload");
                });
            }
            System.out.printf("EARTH_RUNTIME seed=%d seconds=%.3f%n",seed,(System.nanoTime()-started)/1e9);
        }
    }
}
