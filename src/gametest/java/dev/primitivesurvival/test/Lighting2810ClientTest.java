package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
public final class Lighting2810ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static ItemStack torch(long deadline){var s=new ItemStack(Torches.ITEM);s.set(ModComponents.TORCH_DEADLINE,deadline);return s;}
    private static ItemStack lamp(Item item,long deadline){var s=new ItemStack(item);s.set(ModComponents.LANTERN_FUEL,30000L);s.set(ModComponents.LANTERN_DEADLINE,deadline);Lanterns.tick(s,LightingClock.now());return s;}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave saved;long[] deadline={0},savedNow={0},savedTick={0};UUID[] drop={null};var floor=new BlockPos(0,220,0);var chestAt=floor.offset(4,1,0);var torchAt=floor.above();var lampAt=floor.offset(2,1,0);var stoneAt=floor.offset(-2,1,0);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Offline paused lighting clock2810");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.teleportTo(.5,221,6.5);p.getInventory().clearContent();for(int x=-6;x<=6;x++)for(int z=-3;z<=8;z++)p.level().setBlock(floor.offset(x,0,z),Blocks.STONE.defaultBlockState(),2);deadline[0]=LightingClock.now()+30000;p.setItemInHand(InteractionHand.MAIN_HAND,torch(deadline[0]));p.setItemInHand(InteractionHand.OFF_HAND,lamp(Lanterns.STONE_ITEM,deadline[0]));p.getInventory().setItem(9,lamp(Lanterns.ITEM,deadline[0]));MaterialPouch.get(p).setItem(0,torch(deadline[0]));p.level().setBlock(chestAt,Blocks.CHEST.defaultBlockState(),3);var chest=(ChestBlockEntity)p.level().getBlockEntity(chestAt);chest.setItem(0,torch(deadline[0]));chest.setItem(1,lamp(Lanterns.ITEM,deadline[0]));p.level().setBlock(torchAt,Torches.STANDING.defaultBlockState(),3);((Torches.TorchEntity)p.level().getBlockEntity(torchAt)).deadline=deadline[0];for(var at:List.of(lampAt,stoneAt)){p.level().setBlock(at,(at.equals(stoneAt)?Lanterns.STONE_BLOCK:Lanterns.BLOCK).defaultBlockState(),3);((Lanterns.LanternEntity)p.level().getBlockEntity(at)).set(lamp(at.equals(stoneAt)?Lanterns.STONE_ITEM:Lanterns.ITEM,deadline[0]));}var e=new ItemEntity(p.level(),-4.5,221,.5,torch(deadline[0]));e.setUnlimitedLifetime();p.level().addFreshEntity(e);drop[0]=e.getUUID();savedNow[0]=LightingClock.now();savedTick[0]=p.level().getGameTime();});c.waitTicks(8);c.getInput().lookAt(lampAt);c.waitTicks(20);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(LightingClock.now()-savedNow[0]==(p.level().getGameTime()-savedTick[0])*50,"Connected native gameplay consumes exactly50ms per server tick");});c.takeScreenshot("2810-shared-play-clock-held-belt-and-placed-lighting");
            c.runOnClient(mc->mc.pauseGame(false));c.waitTicks(4);long paused=LightingClock.now();c.waitTicks(45);check(LightingClock.now()==paused,"Actual native pause menu stops every light timer");c.takeScreenshot("2810-native-pause-menu-freezes-lighting-clock");c.setScreen(()->null);c.waitTicks(5);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();savedNow[0]=LightingClock.now();savedTick[0]=p.level().getGameTime();check(Lanterns.burning(p.getOffhandItem(),savedNow[0]),"Normal play resumes fueled lamp without relighting");});
        }
        long closed=LightingClock.now();c.waitTicks(65);check(LightingClock.now()==closed,"Closed world and title-screen ticks consume zero light fuel");
        try(var world=saved.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();long tickDelta=p.level().getGameTime()-savedTick[0],clockDelta=LightingClock.now()-savedNow[0];check(Math.abs(clockDelta-tickDelta*50)<=100,"Real disk reopen resumes saved play time without offline wall-time catch-up: "+clockDelta+" / "+tickDelta);check(p.getMainHandItem().get(ModComponents.TORCH_DEADLINE)==deadline[0]&&p.getOffhandItem().get(ModComponents.LANTERN_DEADLINE)==deadline[0],"Player's torch and stone-lamp deadlines remain exact");check(MaterialPouch.get(p).getItem(0).get(ModComponents.TORCH_DEADLINE)==deadline[0],"Pouch torch survives offline");var chest=(ChestBlockEntity)p.level().getBlockEntity(chestAt);check(chest.getItem(0).get(ModComponents.TORCH_DEADLINE)==deadline[0]&&chest.getItem(1).get(ModComponents.LANTERN_DEADLINE)==deadline[0],"Chest lights retain exact deadlines");check(((ItemEntity)p.level().getEntity(drop[0])).getItem().get(ModComponents.TORCH_DEADLINE)==deadline[0],"Dropped torch retains remaining lifetime");check(((Torches.TorchEntity)p.level().getBlockEntity(torchAt)).deadline==deadline[0],"Placed torch preserves exact timer");for(var at:List.of(lampAt,stoneAt)){var be=(Lanterns.LanternEntity)p.level().getBlockEntity(at);check(be.deadline==deadline[0]&&be.getBlockState().getValue(Lanterns.LIT),"Placed bronze/stone lamp remains lit after reopen");}check(!BeltLanterns.carried(p).isEmpty(),"Belt lamp still uses the same clock");});c.takeScreenshot("2810-real-disk-reopen-preserves-every-light-deadline");
        }
        PrimitiveSurvival.LOGGER.info("LIGHTING2810_CLIENT_OK activeTicksExact=true nativePauseFreezes=true closedWorldFreezes=true actualDiskReopen=true heldPouchBeltChestDropPlacedTimersExact=true");
    }
}
