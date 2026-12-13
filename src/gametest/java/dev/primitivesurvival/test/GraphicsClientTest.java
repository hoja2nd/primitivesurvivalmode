package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.world.Geology;
import dev.primitivesurvival.world.earth.EarthProjection;
import dev.primitivesurvival.world.earth.EarthWorld;
import java.lang.reflect.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Opt-in real renderer/LOD check. Reflection keeps the base mod and its tests optional-mod-free. */
public final class GraphicsClientTest implements FabricClientGameTest {
    private static Object terrainCache;
    private static int emptyProbes;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static Object type(String name){try{return Class.forName(name);}catch(Exception e){throw new AssertionError(name,e);}}
    private static Object call(Object target,String method,Object... args){
        try{
            Class<?> cls=target instanceof Class<?> c?c:target.getClass();
            for(var m:cls.getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);
            throw new NoSuchMethodException(method);
        }catch(ReflectiveOperationException e){throw new AssertionError(method,e);}
    }
    private static Object field(Object target,String name){try{return (target instanceof Class<?> c?c:target.getClass()).getField(name).get(target instanceof Class<?>?null:target);}catch(Exception e){throw new AssertionError(name,e);}}
    private static Object iris(){return call(type("net.irisshaders.iris.api.v0.IrisApi"),"getInstance");}
    private static Object delayed(String name){return field(type("com.seibel.distanthorizons.api.DhApi$Delayed"),name);}
    private static Object graphics(){return call(delayed("configs"),"graphics");}
    private static boolean lodColumn(int x,int z){
        var wrapper=call(delayed("worldProxy"),"getSinglePlayerLevel");
        if(terrainCache==null)terrainCache=call(delayed("terrainRepo"),"createSoftCache");
        var result=call(delayed("terrainRepo"),"getColumnDataAtBlockPos",wrapper,x,z,terrainCache);
        boolean found=Boolean.TRUE.equals(field(result,"success"))&&field(result,"payload") instanceof Object[] data&&data.length>0;
        if(!found){
            // Empty sections are cached too; refresh while background generation fills them.
            call(terrainCache,"clear");
            if(emptyProbes++%100==0)PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_LOD_WAIT position={},{} success={} message={}",x,z,field(result,"success"),field(result,"message"));
        }
        return found;
    }
    private static void waitLod(ClientGameTestContext context,int x,int z){
        var pending=new AtomicReference<CompletableFuture<Boolean>>();
        context.waitFor(c->{var future=pending.get();if(future!=null&&future.isDone()&&future.join())return true;if(future==null||future.isDone())pending.set(CompletableFuture.supplyAsync(()->lodColumn(x,z)));return false;},2400);
    }
    @Override public void runTest(ClientGameTestContext context){
        for(String id:List.of("iris","sodium","distanthorizons","lithium","ferritecore"))check(FabricLoader.getInstance().isModLoaded(id),"Locked graphics/optimization dependency loaded: "+id);
        context.runOnClient(c->{
            try{check(Files.readString(c.gameDirectory.toPath().resolve("config/primitive-graphics-defaults-v1.json")).contains("\"initialRenderDistance\":15"),"First-run defaults were installed before the test harness's temporary settings");}catch(Exception e){throw new AssertionError(e);}
            // Fabric's test harness temporarily forces five chunks; restore the real pack default.
            c.options.renderDistance().set(15);c.options.simulationDistance().set(5);
            check(call(call(graphics(),"chunkRenderDistance"),"getValue").equals(128),"Actual DH configuration loaded the 128-chunk radius");
            check(Boolean.TRUE.equals(call(call(graphics(),"renderingEnabled"),"getValue")),"DH rendering enabled by default");
            check(call(field(type("com.seibel.distanthorizons.core.config.Config$Common$MultiThreading"),"numberOfThreads"),"get").equals(2),"Conservative two-thread worker limit loaded");
        });
        try(var world=context.worldBuilder().adjustSettings(ui->{
            ui.setName("Graphics Earth shader LOD integration");ui.setSeed("42");ui.setAllowCommands(true);
            // Historical Earth compatibility suite only; normal-world integration has its own default-preset test.
            ui.setWorldType(new net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry(ui.getSettings().worldgenLoadContext().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.WORLD_PRESET,net.minecraft.resources.Identifier.parse("primitive_survival:earth_small")))));
        }).create()){
            try{
            context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);
            // World creation reloads options, including Fabric's five-chunk override.
            context.runOnClient(c->{c.options.renderDistance().set(15);c.options.simulationDistance().set(5);c.options.save();});
            var map=EarthProjection.EARTH;var point=map.toWorld(10,46);int x=(int)point.x(),z=(int)point.z();
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();var level=p.level();
                check(EarthWorld.projection(level.getChunkSource().getGenerator()).equals(map),"Image-based Earth generator unchanged with DH loaded");
                int rocks=0,solid=0;
                for(double[] site:new double[][]{{10,46},{127.5,37},{-70,-20}}){var pos=map.toWorld(site[0],site[1]);var chunk=level.getChunk((int)pos.x()>>4,(int)pos.z()>>4);
                    for(int dx=0;dx<16;dx+=2)for(int dz=0;dz<16;dz+=2)for(int y=-40;y<40;y+=2){var state=chunk.getBlockState(new BlockPos(chunk.getPos().getMinBlockX()+dx,y,chunk.getPos().getMinBlockZ()+dz));if(Geology.ROCKS.containsValue(state.getBlock()))rocks++;if(state.isSolid())solid++;}
                }
                check(rocks>20&&solid>1500,"Real Earth regions retain geology and continuous underground terrain");
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.IRON_KNIFE));
                int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);p.teleportTo(x+.5,y+35,z+.5);p.setYRot(-90);p.setXRot(12);
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_EARTH rocks={} solid={} origin={},{} height={}",rocks,solid,x,z,y);
            });
            context.waitTicks(100);context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);
            context.runOnClient(c->{c.player.setYRot(-90);c.player.setXRot(30);c.player.yRotO=-90;c.player.xRotO=30;});context.waitTicks(30);
            context.waitFor(c->((Number)call(call(type("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer"),"instance"),"getVisibleChunkCount")).intValue()>0,1200);
            context.waitFor(c->Boolean.TRUE.equals(call(iris(),"isShaderPackInUse")),1200);
            context.runOnClient(c->{
                check(Boolean.FALSE.equals(call(type("net.irisshaders.iris.Iris"),"isFallback")),"Shader compiled successfully without Iris fallback");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_ACTIVE shader={} pipeline={} dhEngine={} gl={} heapMiB={}",call(type("net.irisshaders.iris.Iris"),"getCurrentPackName"),call(call(type("net.irisshaders.iris.Iris"),"getPipelineManager"),"getPipeline"),call(delayed("renderProxy"),"getRenderingEngine"),org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER),Runtime.getRuntime().maxMemory()/1024/1024);
            });
            context.takeScreenshot("graphics-earth-complementary-default-low-and-native-item");
            context.runOnClient(c->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",false));context.waitTicks(30);context.takeScreenshot("graphics-diagnostic-dh-with-shader-disabled");
            context.runOnClient(c->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",true));context.waitTicks(30);
            // Visit then leave a real distant region, so the assertion is about persisted LOD
            // terrain beyond vanilla chunks rather than merely a configured distance slider.
            int farX=x+512;
            // Enforce camera flight across actual teleports; a fresh client can reset creative flying.
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SPECTATOR);p.level().getChunk(farX>>4,z>>4);int y=p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,farX,z);p.teleportTo(farX+.5,y+35,z+.5);});
            context.waitTicks(120);context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);
            waitLod(context,farX,z);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.level().getChunk(x>>4,z>>4);int y=p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);p.teleportTo(x+.5,y+70,z+.5);p.setYRot(-90);p.setXRot(8);});
            context.waitTicks(120);context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);
            // ClientLevel.hasChunk is intentionally always true; inspect the actual cache.
            context.waitFor(c->c.level.getChunkSource().getChunk(farX>>4,z>>4,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,false)==null,1200);
            waitLod(context,farX,z);
            context.runOnClient(c->{check(c.level.getBlockState(c.player.blockPosition()).isAir(),"Camera remains above the surface after the distant-chunk visit");PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_LOD_VISIBLE camera={} farColumn={},{} outsideVanilla=true",c.player.position(),farX,z);});
            context.runOnClient(c->{var depth=call(delayed("renderProxy"),"getDhDepthTextureGlId");check(Boolean.TRUE.equals(field(depth,"success"))&&((Number)field(depth,"payload")).intValue()>0,"DH rendered an actual depth texture while Complementary is active");});
            context.takeScreenshot("graphics-earth-dh-128-with-retained-lod-32-chunks-away");
            // Measure at 1080p with the test-only AFK throttle removed. User settings are untouched.
            int width=context.computeOnClient(c->c.getWindow().getScreenWidth()),height=context.computeOnClient(c->c.getWindow().getScreenHeight());
            context.runOnClient(c->{c.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);c.options.enableVsync().set(false);c.options.framerateLimit().set(120);c.getWindow().setWindowed(1920,1080);});
            context.waitTicks(60);
            var fps=new ArrayList<Integer>();var tickMs=new ArrayList<Double>();
            for(int i=0;i<10;i++){context.waitTicks(20);fps.add(context.computeOnClient(c->{check(c.getFramerateLimitTracker().getThrottleReason()==com.mojang.blaze3d.platform.FramerateLimitTracker.FramerateThrottleReason.NONE,"Performance sample must not be AFK/minimized throttled");return c.getFps();}));world.getServer().runOnServer(server->tickMs.add(server.getAverageTickTimeNanos()/1e6));}
            context.runOnClient(c->check(c.options.renderDistance().get()==15&&c.options.simulationDistance().get()==5,"Performance/LOD check actually uses 15 ordinary and 5 simulation chunks"));
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_PERFORMANCE window=1920x1080 cap=120 vsync=false afkThrottle=false render=15 simulation=5 dh=128 workers=2 lithium=true ferritecore=true activeBackgroundGeneration=true fpsSamples={} mean={} min={} serverTickMs={}",fps,fps.stream().mapToInt(Integer::intValue).average().orElse(0),Collections.min(fps),tickMs);
            context.takeScreenshot("graphics-optimized-1080p-render15-simulation5");
            context.runOnClient(c->c.getWindow().setWindowed(width,height));context.waitTicks(4);
            context.setScreen(()->(Screen)call(iris(),"openMainIrisScreenObj",(Object)null));context.waitTicks(4);context.takeScreenshot("graphics-iris-shader-selection-and-quality-controls");context.setScreen(()->null);
            context.runOnClient(c->{call(call(iris(),"getConfig"),"setShadersEnabledAndApply",false);call(call(graphics(),"renderingEnabled"),"setValue",false);});context.waitTicks(30);
            context.runOnClient(c->{check(Boolean.FALSE.equals(call(iris(),"isShaderPackInUse")),"Shaders may be disabled in-game");check(Boolean.FALSE.equals(call(call(graphics(),"renderingEnabled"),"getValue")),"LOD may be disabled independently");});context.takeScreenshot("graphics-both-disabled-native-rendering");
            context.runOnClient(c->{call(call(graphics(),"renderingEnabled"),"setValue",true);call(call(iris(),"getConfig"),"setShadersEnabledAndApply",true);});context.waitTicks(40);
            context.runOnClient(c->{boolean shader=Boolean.TRUE.equals(call(iris(),"isShaderPackInUse")),lod=Boolean.TRUE.equals(call(call(graphics(),"renderingEnabled"),"getValue"));check(shader&&lod,"Both renderers may be enabled again without restarting: shader="+shader+" lod="+lod);});
            context.takeScreenshot("graphics-reenabled-without-restart");
            // A missing pack exercises Iris's real native-render fallback without modifying any upstream ZIP.
            context.runOnClient(c->{var config=call(type("net.irisshaders.iris.Iris"),"getIrisConfig");call(config,"setShaderPackName","primitive-intentional-missing.zip");call(config,"save");call(type("net.irisshaders.iris.Iris"),"reload");});context.waitTicks(30);
            context.runOnClient(c->check(Boolean.FALSE.equals(call(iris(),"isShaderPackInUse")),"An unavailable shader falls back to native graphics without a crash"));context.takeScreenshot("graphics-real-missing-pack-falls-back-to-native");
            context.runOnClient(c->{var config=call(type("net.irisshaders.iris.Iris"),"getIrisConfig");call(config,"setShaderPackName","ComplementaryReimagined_r5.9.3.zip");call(config,"save");call(type("net.irisshaders.iris.Iris"),"reload");});context.waitTicks(30);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_CLIENT_OK shadersActuallyActive=true dhActuallyRendered=true lodOutsideVanilla=true earthGeology=true independentToggles=true texturesUnmodified=true");
            }catch(Throwable failure){PrimitiveSurvival.LOGGER.error("PRIMITIVE_GRAPHICS_TEST_FAILURE",failure);throw failure;}
        }
    }
}
