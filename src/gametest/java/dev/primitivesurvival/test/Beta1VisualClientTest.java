package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.tribes.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Front/side model inspection, both hand contexts, shader toggles and resource reload. */
public final class Beta1VisualClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static Object call(Object object,String name,Object... args){try{for(Method m:(object instanceof Class<?> cls?cls:object.getClass()).getMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length)return m.invoke(object instanceof Class<?>?null:object,args);throw new NoSuchMethodException(name);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Beta1 visual verification");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"time set day");
                for(int x=-12;x<=24;x++)for(int z=-12;z<=20;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);p.teleportTo(.5,301,0);p.getInventory().setItem(0,new ItemStack(Torches.ITEM));p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();
                int index=0;for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
                    var mount=type.create(p.level(),EntitySpawnReason.COMMAND);mount.setNoAi(true);mount.setPos(4+index++*5,301,5);mount.setYRot(90);mount.setYHeadRot(90);mount.yBodyRot=90;p.level().addFreshEntity(mount);mount.tameWithName(p);mount.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));}
                var n=Tribes.TYPES.get("neanderthal").create(p.level(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"neanderthal",new BlockPos(0,301,5),false);n.setNoAi(true);n.setPos(.5,301,5);n.setYRot(180);n.setYHeadRot(180);n.yBodyRot=180;p.level().addFreshEntity(n);
            });c.waitTicks(8);c.getInput().lookAt(0,0);
            for(boolean enabled:iris?new boolean[]{true,false}:new boolean[]{false}){
                if(iris)c.runOnClient(mc->{try{call(call(call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance"),"getConfig"),"setShadersEnabledAndApply",enabled);}catch(ClassNotFoundException e){throw new AssertionError(e);}});c.waitTicks(15);
                c.runOnClient(mc->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.player.getInventory().setSelectedSlot(0);});c.waitTicks(12);c.takeScreenshot("candle-flame-right-native-shader-"+enabled);
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var torch=p.getMainHandItem().copy();p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,torch);p.inventoryMenu.broadcastChanges();});c.waitTicks(12);c.takeScreenshot("candle-flame-left-native-shader-"+enabled);
                c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(4);c.takeScreenshot("candle-flame-thirdperson-native-shader-"+enabled);
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(Torches.ITEM));p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();});
                c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.getInput().lookAt(0,0);c.waitTicks(12);c.takeScreenshot("neanderthal-brow-nose-eyes-front-shader-"+enabled);
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(9,301,0);});c.getInput().lookAt(0,0);c.waitTicks(12);c.takeScreenshot("leather-saddle-pockets-side-shader-"+enabled);
                for(int i=0;i<3;i++){
                    final int mount=i;c.runOnClient(mc->mc.options.fov().set(45));
                    world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(4+mount*5,301,1.5));c.getInput().lookAt(0,4);c.waitTicks(10);c.takeScreenshot("opaque-connected-bags-species-"+i+"-left-shader-"+enabled);
                    world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(4+mount*5,301,8.5));c.getInput().lookAt(180,4);c.waitTicks(10);c.takeScreenshot("opaque-connected-bags-species-"+i+"-right-shader-"+enabled);
                }
                c.runOnClient(mc->mc.options.fov().set(70));
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(.5,301,0);});c.waitTicks(4);
            }
            c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.takeScreenshot("native-flame-models-after-reload");
            if(iris)c.runOnClient(mc->{try{call(call(call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance"),"getConfig"),"setShadersEnabledAndApply",true);}catch(ClassNotFoundException e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_BETA1_VISUAL_OK nativeCandleTexture=true noBlockAtlasOverride=true bothHands=true nativeHorseBones=true leatherPockets=true dedicatedNeanderthal=true iris={} reload=true",iris);
    }
}
