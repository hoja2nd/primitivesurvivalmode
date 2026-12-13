package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.LogTroughs;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class Trough2854ClientTest implements FabricClientGameTest {
    static final String BLISS="Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip";
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void view(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String name,Vec3 eye,Vec3 target){
        server.accept(p->{p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(eye.x,eye.y,eye.z);});
        c.waitFor(mc->mc.player.position().distanceToSqr(eye)<.01);c.waitTicks(5);Revision2838ClientTest.aim(c,target);c.waitTicks(3);c.takeScreenshot("2854-"+name);
    }
    static void suite(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode){
        view(c,server,mode+"-oak-single-cut-and-rim",new Vec3(-1.7,222.2,-1.7),new Vec3(.5,221.6,.5));
        view(c,server,mode+"-oak-three-shared-grain",new Vec3(-1.7,222.3,4.3),new Vec3(1.5,221.6,6.5));
        view(c,server,mode+"-spruce-two-z-axis",new Vec3(4.2,222.2,-1.8),new Vec3(6.5,221.6,1));
        view(c,server,mode+"-pine-three-water-and-rim",new Vec3(10.2,222.2,-1.8),new Vec3(13.2,221.6,.5));
        view(c,server,mode+"-willow-cut-and-rim",new Vec3(10.3,222.2,4.3),new Vec3(12.5,221.6,6.5));
    }
    static void shader(ClientGameTestContext c,String expected){c.runOnClient(mc->{try{
        var iris=Class.forName("net.irisshaders.iris.Iris");check(expected.equals(iris.getMethod("getCurrentPackName").invoke(null)),"Actual Iris pack name: "+expected);
        var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual rendered shader active");
    }catch(ReflectiveOperationException e){throw new AssertionError(e);}});}
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=FabricLoader.getInstance().isModLoaded("iris");String initial=iris?"complementary":"native";TestWorldSave save;
        c.runOnClient(mc->mc.options.fov().set(55));
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Trough texel scale and Bliss2854");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.getInventory().clearContent();for(int x=-6;x<=28;x++)for(int z=-5;z<=14;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<=227;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                WaterVillage2853GameTests.trough(p.level(),new BlockPos(0,221,0),1,Direction.Axis.X,LogTroughs.BY_LOG.get(Blocks.OAK_LOG),0);
                WaterVillage2853GameTests.trough(p.level(),new BlockPos(0,221,6),3,Direction.Axis.X,LogTroughs.BY_LOG.get(Blocks.OAK_LOG),1);
                WaterVillage2853GameTests.trough(p.level(),new BlockPos(6,221,0),2,Direction.Axis.Z,LogTroughs.BY_LOG.get(Blocks.SPRUCE_LOG),0);
                WaterVillage2853GameTests.trough(p.level(),new BlockPos(12,221,0),3,Direction.Axis.X,LogTroughs.BY_LOG.get(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:pine_log"))),2);
                WaterVillage2853GameTests.trough(p.level(),new BlockPos(12,221,6),1,Direction.Axis.X,LogTroughs.BY_LOG.get(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("primitive_survival:willow_log"))),0);
                p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.teleportTo(-1.7,222.2,-1.7);});
            world.getConnection().waitForChunksRender();c.waitTicks(8);if(iris)shader(c,"ComplementaryReimagined_r5.9.3.zip");suite(c,server,initial);
            if(iris){c.runOnClient(mc->{try{var type=Class.forName("net.irisshaders.iris.Iris");var config=type.getMethod("getIrisConfig").invoke(null);config.getClass().getMethod("setShaderPackName",String.class).invoke(config,BLISS);config.getClass().getMethod("setShadersEnabled",boolean.class).invoke(config,true);config.getClass().getMethod("save").invoke(config);type.getMethod("reload").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}});c.waitTicks(25);shader(c,BLISS);suite(c,server,"bliss");}
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));world.getConnection().waitForChunksRender();
            server.accept(p->{var at=new BlockPos(12,221,0);check(LogTroughs.group(p.level(),at).size()==3&&p.level().getBlockState(at).getValue(LogTroughs.LEVEL)==2,"Disk reopen preserves the original geometry/group and water reserve");});
            view(c,server,(iris?"bliss":"native")+"-real-disk-reopen",new Vec3(10.2,222.2,-1.8),new Vec3(13.2,221.6,.5));if(iris)shader(c,BLISS);
        }
        Revision2854Proof.write(iris?"iris":"native");PrimitiveSurvival.LOGGER.info("TROUGH2854_CLIENT_OK mode={} spans3=true axes2=true nativeAndModWoods=true realDiskReopen=true complementary={} bliss={}",initial,iris,iris);
    }
}
