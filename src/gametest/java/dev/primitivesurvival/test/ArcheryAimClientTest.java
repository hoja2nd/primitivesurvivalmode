package dev.primitivesurvival.test;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.combat.Archery;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Real mouse holds at native pitch limits must restore the original view, without accumulating offsets. */
public final class ArcheryAimClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Native bow fatigue pitch bounds");ui.setAllowCommands(true);}).create()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.teleportTo(.5,301,.5);for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);});c.waitTicks(5);
            for(var bow:new net.minecraft.world.item.Item[]{Archery.LONGBOW,Archery.HORN_BOW})for(float pitch:new float[]{0,90,-90}){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bow));p.getInventory().setItem(1,new ItemStack(Archery.ARROW,64));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.getInput().lookAt(90,pitch);c.getInput().holdMouse(3);c.waitTicks(30);c.runOnClient(mc->check(mc.player.isUsingItem()&&Math.abs(mc.player.getXRot()-pitch)<.001&&Math.abs(mc.player.getYRot()-90)<.001,"Both bows preserve the native initial view, including exact±90degrees"));c.waitTicks(50);
                c.runOnClient(mc->{check(mc.player.getXRot()>=-90&&mc.player.getXRot()<=90,"Fatigue respects native pitch bounds");if(bow==Archery.HORN_BOW)check(Math.abs(mc.player.getYRot()-90)>.02,"Horn fatigue moves actual aim even at a vertical pitch limit");else check(Math.abs(mc.player.getYRot()-90)<.001,"Ordinary bow has not fatigued by80ticks");});c.takeScreenshot("native-aim-bound-"+(bow==Archery.HORN_BOW?"horn":"longbow")+"-"+pitch);c.getInput().releaseMouse(3);c.waitTicks(5);c.runOnClient(mc->check(!mc.player.isUsingItem()&&Math.abs(mc.player.getXRot()-pitch)<.001&&Math.abs(mc.player.getYRot()-90)<.001,"Release restores the original exact pitch and yaw without accumulated drift"));
            }
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ARCHERY_AIM_BOUNDS_OK bothBows=true actualMouseHold=true nativePitchLimits=true earlierHornFatigue=true exactReleaseRestoration=true");
    }
}
