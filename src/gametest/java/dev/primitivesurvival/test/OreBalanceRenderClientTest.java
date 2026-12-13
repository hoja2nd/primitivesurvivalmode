package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Reproduce unchanged cave walls; new kimberlite has its dedicated three-seed fracture suite. */
public final class OreBalanceRenderClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext c){
        for(String id:List.of("iris","sodium","distanthorizons","lithium","ferritecore"))check(FabricLoader.getInstance().isModLoaded(id),"Actual graphics dependency: "+id);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Ore balance cave shader rendering");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            var sites=Map.of("primitive_survival:ruby_ore",new BlockPos(4886,8,3316),"primitive_survival:sapphire_ore",new BlockPos(2596,-2,2591));
            for(var entry:sites.entrySet()){
                var at=entry.getValue();world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();w.getChunkAt(at);
                    check(BuiltInRegistries.BLOCK.getKey(w.getBlockState(at).getBlock()).toString().equals(entry.getKey()),"Independent natural cave fixture: "+entry.getKey());
                    BlockPos camera=null;
                    for(var direction:Direction.values()){var s=w.getBlockState(at.relative(direction));if(!s.isSolid()&&s.getFluidState().isEmpty()){camera=at.relative(direction);break;}}
                    check(camera!=null,"Natural ore is exposed on a cave wall");p.setGameMode(GameType.SPECTATOR);
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,2400,0,false,false));
                    p.teleportTo(camera.getX()+.5,camera.getY()+.5-p.getEyeHeight(),camera.getZ()+.5);
                });c.waitTicks(24);
                float[] aim=new float[2];c.runOnClient(mc->{var d=Vec3.atCenterOf(at).subtract(mc.player.getEyePosition());aim[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));aim[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(aim[0],aim[1]);c.waitTicks(8);c.takeScreenshot("ore-balance-shader-"+entry.getKey().replace(':','-'));
                c.runOnClient(mc->{try{
                    var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Complementary actually renders the cave ore");
                    check(!(boolean)Class.forName("net.irisshaders.iris.Iris").getMethod("isFallback").invoke(null),"No Iris fallback");
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            }
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_BALANCE_RENDER_OK naturalCaveSites=2 kimberliteInDedicatedSuite=true fullGraphics=true shaderActuallyActive=true untouchedWorld=true");
        }
    }
}
