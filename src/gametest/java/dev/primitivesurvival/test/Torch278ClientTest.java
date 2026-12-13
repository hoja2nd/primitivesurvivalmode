package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.core.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Real forty-second wall-clock rendering, native expiry/storage and save/reopen regression. */
public final class Torch278ClientTest implements FabricClientGameTest {
    private static final BlockPos STAND=new BlockPos(-1,301,2),WALL=new BlockPos(2,302,2),CHEST=new BlockPos(5,301,0);
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static ItemStack torch(long end){var s=new ItemStack(Torches.ITEM);s.set(ModComponents.TORCH_DEADLINE,end);return s;}
    private static void until(ClientGameTestContext c,long when){while(dev.primitivesurvival.fire.LightingClock.now()<when)c.waitTicks(2);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave saved;long[] deadline={0},savedDeadline={0};UUID[] ground={null};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Forty-second torch fade278");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");
                for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                p.teleportTo(.5,301,-3.5);p.level().setBlock(WALL.south(),Blocks.STONE.defaultBlockState(),3);
                p.level().setBlock(STAND,Torches.STANDING.defaultBlockState(),3);p.level().setBlock(WALL,Torches.WALL.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.NORTH),3);
                p.level().setBlock(CHEST,Blocks.CHEST.defaultBlockState(),3);
                deadline[0]=dev.primitivesurvival.fire.LightingClock.now();p.getInventory().setItem(0,torch(deadline[0]));p.setItemSlot(EquipmentSlot.OFFHAND,torch(deadline[0]));MaterialPouch.get(p).setItem(0,torch(deadline[0]));((ChestBlockEntity)p.level().getBlockEntity(CHEST)).setItem(0,torch(deadline[0]));
                var drop=new ItemEntity(p.level(),-5,301,0,torch(deadline[0]));drop.setNeverPickUp();p.level().addFreshEntity(drop);ground[0]=drop.getUUID();
                for(var at:new BlockPos[]{STAND,WALL})((Torches.TorchEntity)p.level().getBlockEntity(at)).deadline=deadline[0];p.inventoryMenu.broadcastChanges();
            });c.waitTicks(15);c.getInput().lookAt(0,0);
            for(int age:new int[]{0,10000,20000,30000,39000}){
                until(c,deadline[0]+age);c.runOnClient(mc->{var held=mc.player.getMainHandItem();var f=new TorchFlame(true).extractArgument(held);long elapsed=dev.primitivesurvival.fire.LightingClock.now()-deadline[0];
                    check(Torches.is(held)&&held.get(ModComponents.TORCH_DEADLINE)==deadline[0],"Real held flame keeps its original deadline throughout all forty seconds");check(f.amount()>0&&Math.abs(f.amount()-(1-elapsed/40000F))<.02F,"Actual extracted flame shrinks continuously on wall-clock time");
                    check(DynamicTorchLights.emission(held)>0&&Torches.is(mc.player.getOffhandItem()),"Both hands remain lit until the endpoint");
                    check(mc.level.getBlockState(STAND).is(Torches.STANDING)&&mc.level.getBlockState(WALL).is(Torches.WALL),"Both installed native torch types remain present during shrinkage");
                });c.takeScreenshot("278-torch-fade-"+age+"ms");
                if(age==10000){c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(2);c.takeScreenshot("278-third-person-both-hands-during-fade");c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));}
            }
            c.waitFor(mc->mc.player.getMainHandItem().is(ModItems.KINDLING)&&mc.player.getOffhandItem().is(ModItems.KINDLING)&&mc.level.isEmptyBlock(STAND)&&mc.level.isEmptyBlock(WALL));
            c.runOnClient(mc->{check(dev.primitivesurvival.fire.LightingClock.now()-deadline[0]<43000,"The end immediately extinguishes without any one-minute ember wait");check(DynamicTorchLights.emission(mc.player.getMainHandItem())==0,"Extinguished hands emit no dynamic light");});c.takeScreenshot("278-immediate-extinction-no-ember");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(MaterialPouch.get(p).getItem(0).is(ModItems.KINDLING)&&((ChestBlockEntity)p.level().getBlockEntity(CHEST)).getItem(0).is(ModItems.KINDLING),"Pouch and native chest share the same actual expiry");check(((ItemEntity)p.level().getEntity(ground[0])).getItem().is(ModItems.KINDLING),"Dropped items expire on their native entity tick");
                savedDeadline[0]=dev.primitivesurvival.fire.LightingClock.now()-20000;p.getInventory().setItem(0,torch(savedDeadline[0]));p.inventoryMenu.broadcastChanges();
            });c.waitTicks(3);
        }
        try(var world=saved.open()){
            world.getConnection().waitForChunksRender();c.waitTicks(5);c.runOnClient(mc->{var held=mc.player.getMainHandItem();check(Torches.is(held)&&held.get(ModComponents.TORCH_DEADLINE)==savedDeadline[0],"Actual disk reopen preserves the original UTC deadline without refueling");check(new TorchFlame(true).extractArgument(held).amount()<.5F,"Reopened flame keeps shrinking during time spent disconnected");});c.takeScreenshot("278-fading-torch-after-disk-reopen");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getMainHandItem().set(ModComponents.TORCH_DEADLINE,dev.primitivesurvival.fire.LightingClock.now()-40001);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(ModItems.KINDLING));
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually renders the final torch run with a shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("TORCH278_CLIENT_OK realFortySeconds=true bothHands=true standingAndWall=true thirdPerson=true noEmber=true immediateKindling=true chestPouchGround=true diskReopen=true");
    }
}
