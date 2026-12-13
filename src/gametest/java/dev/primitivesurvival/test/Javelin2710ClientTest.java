package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.combat.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class Javelin2710ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Matrix4f matrix(){var f=FirstPersonPassChecks.latest;return new Matrix4f(f.view()).mul(f.wrist());}
    private static float angle(Matrix4f a,Matrix4f b){var x=a.getUnnormalizedRotation(new Quaternionf());var y=b.getUnnormalizedRotation(new Quaternionf());return (float)Math.toDegrees(2*Math.acos(Math.clamp(Math.abs(x.dot(y)),0,1)));}
    @Override public void runTest(ClientGameTestContext c){
        FirstPersonPassChecks.enabled=true;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Visible first-person javelin throw2710");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();ArmJointChecks.verify(c);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitFor(mc->mc.player.getY()>220);c.getInput().lookAt(0,0);
            for(var hand:InteractionHand.values()){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(Javelins.ITEMS.get("obsidian")));p.inventoryMenu.broadcastChanges();});c.waitTicks(18);var arm=c.computeOnClient(mc->hand.asArm(mc.player.getMainArm()));long before=FirstPersonPassChecks.frames;c.waitTicks(2);c.runOnClient(mc->FirstPersonPassChecks.verify(arm,before));var idle=matrix();c.takeScreenshot("2710-"+hand+"-idle");
                c.getInput().holdMouse(3);c.waitTicks(8);c.takeScreenshot("2710-"+hand+"-drawing-back");c.waitTicks(17);c.runOnClient(mc->{check(AtlatlMotion.pose(mc.player,arm,0).windup()>.9F,"Actual right-click reaches the preparation pose");FirstPersonPassChecks.verify(arm,before);});var charged=matrix();check(angle(idle,charged)>45,"The actual rendered arm AND loaded javelin rotate visibly, rather than barely moving");c.takeScreenshot("2710-"+hand+"-fully-drawn");
                c.getInput().releaseMouse(3);c.waitFor(mc->FirstPersonPassChecks.latest.arm()==arm&&FirstPersonPassChecks.latest.motion().throwing()&&FirstPersonPassChecks.latest.motion().stroke()>.8F);c.runOnClient(mc->FirstPersonPassChecks.verify(arm,before));var released=matrix();check(angle(charged,released)>55,"The actual confirmed throw makes a broad forward sweep from its preparation pose");c.takeScreenshot("2710-"+hand+"-forward-release");c.waitTicks(18);c.runOnClient(mc->check(!mc.player.getItemInHand(hand).has(DataComponents.CHARGED_PROJECTILES)&&!AtlatlMotion.pose(mc.player,arm,0).throwing(),"Only the confirmed projectile leaves; the empty launcher settles back"));c.takeScreenshot("2710-"+hand+"-empty-return");PrimitiveSurvival.LOGGER.info("JAVELIN2710_ANGLES hand={} draw={} release={}",hand,angle(idle,charged),angle(charged,released));
            }
            // All five material pictures keep the same connected hand and native camera frame.
            for(var entry:Javelins.ITEMS.entrySet())for(var hand:InteractionHand.values())for(boolean loaded:new boolean[]{true,false}){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var stack=new ItemStack(entry.getValue());if(!loaded)stack.remove(DataComponents.CHARGED_PROJECTILES);p.setItemInHand(hand,stack);p.inventoryMenu.broadcastChanges();});c.waitTicks(15);long before=FirstPersonPassChecks.frames;c.waitTicks(2);c.runOnClient(mc->FirstPersonPassChecks.verify(hand.asArm(mc.player.getMainArm()),before));
            }
            for(int yaw:new int[]{0,90,180,270})for(int pitch:new int[]{-90,0,90}){c.getInput().lookAt(yaw,pitch);long before=FirstPersonPassChecks.frames;c.waitTicks(4);c.runOnClient(mc->FirstPersonPassChecks.verify(InteractionHand.OFF_HAND.asArm(mc.player.getMainArm()),before));}
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(Javelins.ITEMS.get("iron")));p.inventoryMenu.broadcastChanges();});c.waitTicks(18);c.getInput().lookAt(0,0);c.getInput().holdMouse(3);c.waitTicks(1);c.getInput().releaseMouse(3);c.waitTicks(9);c.runOnClient(mc->{var m=AtlatlMotion.pose(mc.player,mc.player.getMainArm(),0);check(mc.player.getMainHandItem().has(DataComponents.CHARGED_PROJECTILES)&&!m.throwing()&&m.stroke()==0,"A cancelled short charge never plays the forward throw or consumes the dart");});
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually renders this run with its shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }finally{FirstPersonPassChecks.enabled=false;}
        PrimitiveSurvival.LOGGER.info("JAVELIN2710_CLIENT_OK realBroadDrawAndThrow=true bothHands=true materials5LoadedEmpty=true wristConnected=true capsHidden=true cameraHeadingsPitch=true cancellation=true");
    }
}
