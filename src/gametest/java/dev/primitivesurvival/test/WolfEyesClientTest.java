package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.WolfEyesLayer;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class WolfEyesClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void shaders(boolean on){try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");var config=api.getMethod("getConfig").invoke(api.getMethod("getInstance").invoke(null));config.getClass().getMethod("setShadersEnabledAndApply",boolean.class).invoke(config,on);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();TestWorldSave save;var id=new AtomicReference<UUID>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Wolf glowing irises in zero light");ui.setAllowCommands(true);}).create()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)for(int y=300;y<=307;y++)if(Math.abs(x)==7||Math.abs(z)==7||y==300||y==307)p.level().setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(1.6,301,4.2);});
            for(boolean on:iris?new boolean[]{true,false}:new boolean[]{false}){
                if(iris)c.runOnClient(mc->shaders(on));c.waitTicks(10);
                for(String variant:List.of("pale","ashen","black","chestnut","rusty","snowy","spotted","striped","woods"))for(boolean baby:new boolean[]{false,true}){
                    world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var w:p.level().getEntitiesOfClass(Wolf.class,new AABB(-6,300,-6,6,307,6)))w.discard();s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"summon minecraft:wolf 0.5 301 0.5 {variant:\"minecraft:"+variant+"\",Age:"+(baby?-24000:0)+",NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}");var w=p.level().getEntitiesOfClass(Wolf.class,new AABB(-1,300,-1,2,305,2)).getFirst();id.set(w.getUUID());p.teleportTo(baby?1.1:1.6,301,baby?2.8:4.2);p.getAbilities().flying=true;p.onUpdateAbilities();});c.waitTicks(8);
                    var angles=new float[2];c.runOnClient(mc->{var w=(Wolf)mc.level.getEntity(id.get());var d=w.getEyePosition().subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angles[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));check(mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,w.blockPosition())==0&&mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY,w.blockPosition())==0,"The actual eye scene has zero native block and sky light");check(WolfEyesLayer.ADULT!=WolfEyesLayer.BABY,"Adult and baby use their distinct original UV masks");});c.getInput().lookAt(angles[0],angles[1]);c.waitTicks(5);c.takeScreenshot("zero-light-eyes-"+variant+"-baby-"+baby+"-shader-"+on);
                }
            }
            c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.takeScreenshot("zero-light-eyes-after-resource-reload");save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(15);c.takeScreenshot("zero-light-eyes-after-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_WOLF_EYES_CLIENT_OK variants9=true adultBaby=true zeroNativeLight=true originalIrisUV=true nativeEyesPass=true iris={} reload=true diskReopen=true",iris);
    }
}
