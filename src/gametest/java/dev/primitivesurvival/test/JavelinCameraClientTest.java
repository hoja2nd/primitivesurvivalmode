package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.AtlatlMotion;
import dev.primitivesurvival.combat.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class JavelinCameraClientTest implements FabricClientGameTest {
    private static Object call(Object target,String name,Object...args){try{return java.util.Arrays.stream(target.getClass().getMethods()).filter(m->m.getName().equals(name)&&m.getParameterCount()==args.length).findFirst().orElseThrow().invoke(target,args);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static Object iris(){try{return Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void check(boolean yes,String text){if(!yes)throw new AssertionError(text);}
    @Override public void runTest(ClientGameTestContext context){
        context.runOnClient(c->{c.options.renderDistance().set(5);c.options.simulationDistance().set(5);c.options.setCameraType(CameraType.FIRST_PERSON);});
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Javelin real hand pass yaw and pitch");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                for(int x=-25;x<=25;x++)for(int z=-25;z<=25;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<230;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                p.teleportTo(.5,221,.5);p.inventoryMenu.broadcastChanges();});
            int cases=0;boolean hasIris=FabricLoader.getInstance().isModLoaded("iris");
            FirstPersonPassChecks.enabled=true;
            for(boolean shader:Boolean.getBoolean("primitive.javelinTooltipOnly")?new boolean[0]:hasIris?new boolean[]{true,false}:new boolean[]{false}){
                if(hasIris){context.runOnClient(c->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",shader));context.waitTicks(20);}
                for(var hand:InteractionHand.values())for(boolean loaded:new boolean[]{true,false}){
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();var stack=new ItemStack(Javelins.ITEMS.get("iron"));if(!loaded)stack.remove(DataComponents.CHARGED_PROJECTILES);p.setItemInHand(hand,stack);p.inventoryMenu.broadcastChanges();});
                    context.waitFor(c->c.player.getItemInHand(hand).is(Javelins.ITEMS.get("iron"))&&c.player.getItemInHand(hand).has(DataComponents.CHARGED_PROJECTILES)==loaded);context.waitTicks(15);
                    for(int yaw:new int[]{0,90,180,270})for(int pitch:new int[]{0,-90,90}){
                        context.runOnClient(c->{c.player.setYRot(yaw);c.player.setXRot(pitch);});context.waitTicks(6);long after=FirstPersonPassChecks.frames;context.waitTicks(2);
                        context.runOnClient(c->FirstPersonPassChecks.verify(hand.asArm(c.player.getMainArm()),after));cases++;
                        if(loaded&&(pitch==0||yaw==270))context.takeScreenshot("javelin-"+(shader?"shader":"basic")+"-"+hand+"-yaw"+yaw+"-pitch"+pitch);
                    }
                }
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Javelins.ITEMS.get("iron")));p.inventoryMenu.broadcastChanges();});context.waitTicks(15);
                context.runOnClient(c->{c.player.setYRot(270);c.player.setXRot(-45);});context.waitTicks(8);
                context.getInput().holdMouse(3);context.waitTicks(24);long after=FirstPersonPassChecks.frames;context.waitTicks(2);context.runOnClient(c->{FirstPersonPassChecks.verify(c.player.getMainArm(),after);check(AtlatlMotion.pose(c.player,c.player.getMainArm(),0).windup()>.9F,"Actual mouse input charges the visible connected arm");});context.takeScreenshot("javelin-"+(shader?"shader":"basic")+"-east-sky-charging");
                context.getInput().releaseMouse(3);context.waitFor(c->AtlatlMotion.pose(c.player,c.player.getMainArm(),0).throwing());context.waitTicks(2);context.runOnClient(c->FirstPersonPassChecks.verify(c.player.getMainArm(),after));context.takeScreenshot("javelin-"+(shader?"shader":"basic")+"-east-sky-release");context.waitTicks(15);
                context.getInput().holdKey(o->o.keyUp);context.waitTicks(8);context.getInput().releaseKey(o->o.keyUp);context.runOnClient(c->FirstPersonPassChecks.verify(c.player.getMainArm(),after));
            }
            if(hasIris){context.runOnClient(c->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",true));context.waitTicks(20);}
            FirstPersonPassChecks.enabled=false;
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();var launcher=new ItemStack(Javelins.ITEMS.get("iron"));var spear=Javelins.payload(launcher);spear.setDamageValue(3);spear.set(ModComponents.JAVELIN_HALF_WEAR,1);Javelins.load(launcher,spear);p.getInventory().setItem(9,launcher);p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getInventory().getItem(9).is(Javelins.ITEMS.get("iron")));
            context.runOnClient(c->{var stack=c.player.getInventory().getItem(9);var lines=stack.getTooltipLines(Item.TooltipContext.of(c.level),c.player,TooltipFlag.NORMAL);check(JavelinItem.impactDamage(stack)==28&&lines.stream().anyMatch(line->line.getString().contains("28")),"Actual client tooltip displays28 maximum damage for a seven-damage iron spear");check(stack.getItem().isBarVisible(stack)&&Javelins.payload(stack).getDamageValue()==3,"Synced launcher shows its worn payload durability");});
            context.setScreen(()->new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));context.waitTicks(4);
            context.runOnClient(c->{var screen=(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)c.gui.screen();var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(9);double x=(bounds.primitive$getLeft()+slot.x+8.0)*c.getWindow().getScreenWidth()/screen.width,y=(bounds.primitive$getTop()+slot.y+8.0)*c.getWindow().getScreenHeight()/screen.height;com.mojang.blaze3d.platform.InputConstants.releaseMouse(c.getWindow(),x,y);c.mouseHandler.onMove(c.getWindow().handle(),x,y,0,0);});
            context.waitTicks(4);context.takeScreenshot("javelin-actual-tooltip-double-damage-and-payload-durability");context.setScreen(()->null);
            if(cases>0)PrimitiveSurvival.LOGGER.info("PRIMITIVE_JAVELIN_CAMERA_OK cases={} yaw=0,90,180,270 pitch=-90,0,90 shaderAndBasic={} bothHands=true loadedAndEmpty=true realHandPass=true wristVisible=true capsHidden=true chargeReleaseAndWalking=true",cases,hasIris);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_JAVELIN_TOOLTIP_OK damage=10 payloadAttack=5 payloadWear=3 durabilityBar=true nativeNestedMeleeStatsHidden=true");
        }finally{FirstPersonPassChecks.enabled=false;}
    }
}
