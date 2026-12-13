package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.combat.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class JavelinLower288ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static float wristY(){var f=FirstPersonPassChecks.latest;var point=new Matrix4f(f.view()).mul(f.wrist()).transformPosition(0,0,0,new Vector3f());return new Matrix4f().perspective((float)Math.toRadians(f.fov()),f.aspect(),.05F,100).transformProject(point).y;}
    @Override public void runTest(ClientGameTestContext c){
        FirstPersonPassChecks.enabled=true;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Downward first-person javelin follow-through288");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(var at:BlockPos.betweenClosed(new BlockPos(-15,220,-15),new BlockPos(15,220,15)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);});c.waitTicks(12);
            for(var hand:InteractionHand.values())for(int yaw:new int[]{0,90,180,270}){
                c.getInput().lookAt(yaw,0);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(Javelins.ITEMS.get("stone")));p.inventoryMenu.broadcastChanges();});c.waitTicks(18);var arm=c.computeOnClient(mc->hand.asArm(mc.player.getMainArm()));long before=FirstPersonPassChecks.frames;c.waitTicks(2);c.runOnClient(mc->FirstPersonPassChecks.verify(arm,before));float idle=wristY();c.takeScreenshot("288-javelin-"+hand+"-"+yaw+"-idle");
                c.getInput().holdMouse(3);c.waitTicks(25);c.runOnClient(mc->{FirstPersonPassChecks.verify(arm,before);check(AtlatlMotion.pose(mc.player,arm,0).windup()>.9,"Real mouse reaches full windup");});float charged=wristY();c.takeScreenshot("288-javelin-"+hand+"-"+yaw+"-drawn");
                c.getInput().releaseMouse(3);c.waitFor(mc->{var m=FirstPersonPassChecks.latest.motion();return FirstPersonPassChecks.latest.arm()==arm&&m.throwing()&&m.releaseAge()>=5&&m.releaseAge()<8;});c.runOnClient(mc->FirstPersonPassChecks.verify(arm,before,true));float down=wristY();check(down<charged-.5F,"Real hand pass visibly lowers wrist after release: idle="+idle+" charged="+charged+" lowered="+down);c.takeScreenshot("288-javelin-"+hand+"-"+yaw+"-downward-follow-through");c.waitTicks(18);c.runOnClient(mc->{FirstPersonPassChecks.verify(arm,before);check(!AtlatlMotion.pose(mc.player,arm,0).throwing()&&!mc.player.getItemInHand(hand).has(DataComponents.CHARGED_PROJECTILES),"Confirmed shot empties launcher and ends follow-through");});check(Math.abs(wristY()-idle)<.15,"Actual wrist returns to original idle instead of remaining raised or dropped");c.takeScreenshot("288-javelin-"+hand+"-"+yaw+"-returned");PrimitiveSurvival.LOGGER.info("JAVELIN288_DOWN hand={} yaw={} idle={} charged={} down={} return={}",hand,yaw,idle,charged,down,wristY());
            }
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Javelins.ITEMS.get("iron")));p.inventoryMenu.broadcastChanges();});c.waitTicks(18);c.getInput().holdMouse(3);c.waitTicks(1);c.getInput().releaseMouse(3);c.waitTicks(9);c.runOnClient(mc->{var m=AtlatlMotion.pose(mc.player,mc.player.getMainArm(),0);check(mc.player.getMainHandItem().has(DataComponents.CHARGED_PROJECTILES)&&!m.throwing()&&FirstPersonJavelinPose.followThrough(m)==0,"Cancelled short charge keeps dart and never lowers arm as a shot");});c.takeScreenshot("288-javelin-cancel-keeps-loaded-neutral-arm");
            // Confirm a throw even if the client missed the entire charge and the inventory was already reloaded.
            c.waitTicks(12);
            world.getServer().runOnServer(s->{
                var player=world.getConnection().getServerPlayer();
                var launcher=player.getMainHandItem();
                check(launcher.getItem().releaseUsing(launcher,player.level(),player,71980),"The server really spawns the projectile");
                player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Javelins.ITEMS.get("iron")));
                player.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc->FirstPersonPassChecks.latest.motion().throwing()&&FirstPersonJavelinPose.followThrough(FirstPersonPassChecks.latest.motion())>.7F);
            c.takeScreenshot("2873-confirmed-throw-lowers-hand-after-immediate-reload");
            c.waitTicks(15);
            for(int pitch:new int[]{-90,90}){c.getInput().lookAt(90,pitch);long before=FirstPersonPassChecks.frames;c.waitTicks(4);c.runOnClient(mc->FirstPersonPassChecks.verify(mc.player.getMainArm(),before));c.takeScreenshot("288-javelin-returned-extreme-pitch-"+pitch);}
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(Exception e){throw new AssertionError(e);}});
        }finally{FirstPersonPassChecks.enabled=false;}
        PrimitiveSurvival.LOGGER.info("JAVELIN288_CLIENT_OK realDownwardFollowThrough=true bothHands=true fourHeadings=true idleReturn=true cancelledChargeUnchanged=true capsHidden=true rigidGripPreserved=true");
    }
}
