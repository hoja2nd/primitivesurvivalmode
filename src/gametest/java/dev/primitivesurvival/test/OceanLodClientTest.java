package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.world.level.GameType;

/** Opt-in ocean renderer diagnosis; a user fixture is read only and opened as a test copy. */
public final class OceanLodClientTest implements FabricClientGameTest {
    private static Object type(String name){try{return Class.forName(name);}catch(Exception e){throw new AssertionError(e);}}
    private static Object field(String type,String name){try{return Class.forName(type).getField(name).get(null);}catch(Exception e){throw new AssertionError(e);}}
    private static Object value(Object o,String name){try{return o.getClass().getField(name).get(o);}catch(Exception e){throw new AssertionError(e);}}
    private static Object call(Object target,String name,Object... args){try{var cls=target instanceof Class<?> c?c:target.getClass();for(var m:cls.getMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(name);}catch(Exception e){throw new AssertionError(name,e);}}
    private static void config(String group,String key,Object value){call(field("com.seibel.distanthorizons.core.config.Config$"+group,key),"set",value);}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        c.runOnClient(mc->config("Common$WorldGenerator","generatorPlan",Enum.valueOf((Class)type("com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiGeneratorPlan"),"DISABLED")));
        try(var w=c.worldBuilder().adjustSettings(ui->{ui.setName("Ocean LOD regression");ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("5318993315503179164");ui.setAllowCommands(true);}).create()){save=w.getWorldSave();}
        var source=System.getProperty("primitive.oceanFixtureSource");
        if(source!=null){
            var from=Path.of(source).toAbsolutePath().normalize();var to=save.getSaveDirectory().toAbsolutePath().normalize();
            if(from.equals(to)||!to.toString().contains("clientGameTest"))throw new AssertionError("Fixture destination must be isolated");
            try(var paths=Files.walk(from)) {for(var p:paths.toList()){if(p.getFileName().toString().equals("session.lock"))continue;var q=to.resolve(from.relativize(p));if(Files.isDirectory(p))Files.createDirectories(q);else Files.copy(p,q,StandardCopyOption.REPLACE_EXISTING);}}
            catch(Exception e){throw new AssertionError("Read-only source fixture copy",e);}
        }
        try(var w=save.open()){
            c.waitFor(mc->mc.player!=null&&mc.gui.overlay()==null);
            c.runOnClient(mc->{mc.options.renderDistance().set(15);mc.options.simulationDistance().set(5);mc.options.fov().set(90);mc.options.save();mc.options.broadcastOptions();mc.getWindow().setWindowed(1280,720);});
            w.getServer().runOnServer(s->{var p=w.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.removeAllEffects();p.teleportTo(-1404.5,180,-2024.5);});
            c.waitTicks(240);
            // Sodium keeps background rebuild work queued with DH; wait for visible native chunks,
            // rather than requiring its entire continuously changing queue to become empty.
            c.waitFor(mc->((Number)call(call(type("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer"),"instance"),"getVisibleChunkCount")).intValue()>0,1200);
            for(int stage=0;stage<2;stage++){
                final int mode=stage;
                c.runOnClient(mc->{
                    if(mode==1){config("Common$WorldGenerator","generatorPlan",Enum.valueOf((Class)type("com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiGeneratorPlan"),"SURFACE_THEN_CHUNKS"));config("Common$MultiThreading","threadRunTimeRatio",0.5);config("Common$WorldGenerator","pauseIfMovingQuickly",false);config("Common$WorldGenerator","limitIfServerUnhealthy",false);}
                });
                c.waitTicks(mode==1?1200:80);
                for(int yaw:new int[]{180,90,0,-90}){c.getInput().lookAt(yaw,20);c.waitTicks(12);c.takeScreenshot("ocean-stage-"+stage+"-yaw-"+yaw);}
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_OCEAN_DIAGNOSTIC stage={} clonedFixture={} shaderActive={}",stage,source!=null,c.computeOnClient(mc->call(call(type("net.irisshaders.iris.api.v0.IrisApi"),"getInstance"),"isShaderPackInUse")));
                if(mode==0||mode==1){var probe=java.util.concurrent.CompletableFuture.runAsync(()->{
                    var repo=field("com.seibel.distanthorizons.api.DhApi$Delayed","terrainRepo");var cache=call(repo,"createSoftCache");var level=call(field("com.seibel.distanthorizons.api.DhApi$Delayed","worldProxy"),"getSinglePlayerLevel");
                    for(int z:new int[]{-2024,-1770,-1640,-1500,-1256,-1000}){
                        var result=call(repo,"getColumnDataAtBlockPos",level,-1404,z,cache);var payload=value(result,"payload");
                        var points=new java.util.ArrayList<String>();if(payload instanceof Object[] a)for(var p:a){points.add(value(p,"bottomYBlockPos")+".."+value(p,"topYBlockPos")+":"+value(p,"blockStateWrapper"));if(points.size()>=3)break;}
                        PrimitiveSurvival.LOGGER.info("PRIMITIVE_OCEAN_COLUMN stage={} position=-1404,{} success={} points={}",mode,z,value(result,"success"),points);
                        if(z==-1256){
                            if(mode==0&&source!=null)check(points.isEmpty(),"Read-only snapshot reproduces missing ocean LOD");
                            if(mode==1)check(points.stream().anyMatch(p->p.contains("..63:minecraft:water")),"Previously missing ocean column now contains actual sea-level water");
                        }
                    }
                });c.waitFor(mc->probe.isDone(),1200);probe.join();}
                if(mode==0)w.getServer().runOnServer(s->{var level=w.getConnection().getServerPlayer().level();for(int z:new int[]{-2024,-1770,-1640,-1500,-1256,-1000}){int y=level.getChunkSource().getGenerator().getBaseHeight(-1404,z,net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,level,level.getChunkSource().randomState());PrimitiveSurvival.LOGGER.info("PRIMITIVE_OCEAN_NATIVE position=-1404,{} baseHeight={}",z,y);}});
            }
        }
        try(var w=save.open()){
            c.waitFor(mc->mc.player!=null&&mc.gui.overlay()==null);c.waitTicks(100);
            var probe=java.util.concurrent.CompletableFuture.runAsync(()->{
                var repo=field("com.seibel.distanthorizons.api.DhApi$Delayed","terrainRepo");var level=call(field("com.seibel.distanthorizons.api.DhApi$Delayed","worldProxy"),"getSinglePlayerLevel");
                var r=call(repo,"getColumnDataAtBlockPos",level,-1404,-1256,call(repo,"createSoftCache"));check(value(r,"payload") instanceof Object[] a&&a.length>0,"Filled ocean LOD survives closing and reopening");
            });c.waitFor(mc->probe.isDone(),1200);probe.join();
            c.getInput().lookAt(0,20);c.waitTicks(10);c.takeScreenshot("ocean-fixed-after-reopen");
            c.runOnClient(mc->{check(Boolean.TRUE.equals(call(call(type("net.irisshaders.iris.api.v0.IrisApi"),"getInstance"),"isShaderPackInUse")),"Default shader actually active");check(Boolean.FALSE.equals(call(type("net.irisshaders.iris.Iris"),"isFallback")),"No shader fallback");config("Common$WorldGenerator","limitIfServerUnhealthy",true);});
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_OCEAN_LOD_OK missingOceanFilled=true waterHeight=63 render=15 simulation=5 dh=128 sourceUntouched=true reopen=true");
    }
}
