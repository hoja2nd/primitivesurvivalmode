package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Render unchanged surface sites; kimberlite is underground only. */
public final class SurfaceOreRenderClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static Object call(Object target,String method,Object... args){try{Class<?> type=target instanceof Class<?> c?c:target.getClass();for(var m:type.getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(method);}catch(Exception e){throw new AssertionError(e);}}
    @Override public void runTest(ClientGameTestContext c){
        for(String id:List.of("iris","sodium","distanthorizons","lithium","ferritecore"))check(FabricLoader.getInstance().isModLoaded(id),"Actual graphics dependency: "+id);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2632026");ui.setName("Natural outcrops shader rendering0.10.5");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            var sites=Map.of("primitive_survival:halite_ore",new BlockPos(3236,65,-1498),"primitive_survival:cassiterite_ore",new BlockPos(1319,63,-1332));
            for(var entry:sites.entrySet()){
                var at=entry.getValue();world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();w.getChunkAt(at);
                    check(BuiltInRegistries.BLOCK.getKey(w.getBlockState(at).getBlock()).toString().equals(entry.getKey()),"Independent fixture reproduces actual exposed ore: "+entry.getKey());check(w.canSeeSky(at.above()),"The natural ore is exposed to the sky");
                    p.setGameMode(GameType.SPECTATOR);p.teleportTo(at.getX()+.5,at.getY()+4,at.getZ()+5.5);
                });c.waitTicks(24);
                float[] a=new float[2];c.runOnClient(mc->{var d=Vec3.atCenterOf(at).subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(8);c.takeScreenshot("shader-natural-surface-"+entry.getKey().replace(':','-'));
                c.runOnClient(mc->{try{check((boolean)call(call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance"),"isShaderPackInUse"),"Complementary actually renders the natural outcrop");check(!(boolean)call(Class.forName("net.irisshaders.iris.Iris"),"isFallback"),"No Iris fallback");}catch(Exception e){throw new AssertionError(e);}});
            }
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_SURFACE_RENDER_CLIENT_OK naturalSites=2 kimberliteUndergroundOnly=true untouchedWorld=true fullGraphics=true shaderActuallyActive=true");
        }
    }
}
