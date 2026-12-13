package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.CarcassScreen;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.storage.MaterialPouch;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
public final class CarcassInteractionClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context){
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Camel carcass and held torch priority");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();var at=new java.util.concurrent.atomic.AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();var origin=p.blockPosition().above(6);at.set(origin);
                for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)for(int y=0;y<8;y++)p.level().setBlock(origin.offset(x,y,z),y==0?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
                var camel=EntityTypes.CAMEL.create(p.level(),EntitySpawnReason.COMMAND);camel.setYRot(0);camel.setPos(Vec3.atCenterOf(origin.above()));var body=Carcasses.create(p.level(),camel);
                p.teleportTo(origin.getX()+1.5,origin.getY()+1,origin.getZ()+3.5);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Torches.ITEM));
                var pouch=MaterialPouch.get(p);pouch.setItem(0,new ItemStack(ModItems.STONE_KNIFE));
                pouch.setItem(53,body.getItem(2).copyWithCount(63));p.inventoryMenu.broadcastChanges();});
            context.waitTicks(15);context.getInput().lookAt(at.get().offset(1,2,0));context.waitTicks(3);
            context.runOnClient(c->{if(!(c.hitResult instanceof EntityHitResult hit)||!(hit.getEntity() instanceof CarcassEntity)||hit.getLocation().y<at.get().getY()+1.4)throw new AssertionError("Camel torso must be targetable above the old tiny box");});
            context.getInput().holdMouse(3);context.waitTicks(5);context.getInput().releaseMouse(3);context.waitFor(c->c.gui.screen() instanceof CarcassScreen);context.takeScreenshot("camel-carcass-opened-with-held-torch");
            context.waitFor(mc->!mc.player.containerMenu.getSlot(2).getItem().isEmpty());
            int bones=context.computeOnClient(mc->mc.player.containerMenu.getSlot(2).getItem().getCount());
            context.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,2,0,ContainerInput.QUICK_MOVE,mc.player));
            context.waitFor(mc->mc.player.containerMenu.getSlot(2).getItem().isEmpty());
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().containerMenu.getSlot(2).getItem().isEmpty());
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                var stack=MaterialPouch.get(p).getItem(53);
                int overflow=p.getInventory().countItem(stack.getItem());
                if(bones<2||stack.getCount()!=64||overflow!=bones-1)throw new AssertionError("Actual carcass transfer expected one unit in the pouch: extracted="+bones+" pouch="+stack+" overflow="+overflow);
            });
            PrimitiveSurvival.LOGGER.info("CARCASS_POUCH_CLIENT_OK extracted={} pouchTopUp=1 overflow={}",bones,bones-1);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();if(!p.getMainHandItem().is(Torches.ITEM))throw new AssertionError("Carcass interaction must preserve the held torch");MaterialPouch.get(p).setItem(0,ItemStack.EMPTY);});
            context.waitFor(c->c.gui.screen()==null);context.getInput().holdMouse(3);context.waitTicks(5);context.getInput().releaseMouse(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();if(p.containerMenu!=p.inventoryMenu||!p.getMainHandItem().is(Torches.ITEM))throw new AssertionError("No knife must deny opening and still prevent torch placement on the carcass");});
            context.takeScreenshot("camel-carcass-no-knife-torch-not-placed");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();
                for(var body:p.level().getEntitiesOfClass(CarcassEntity.class,p.getBoundingBox().inflate(12)))body.discard();
                var cow=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setPos(Vec3.atCenterOf(at.get().above()));p.level().addFreshEntity(cow);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.OBSIDIAN_SPEAR));p.inventoryMenu.broadcastChanges();});
            context.waitTicks(12);context.getInput().lookAt(at.get().above());context.waitTicks(3);context.takeScreenshot("obsidian-spear-held-forward");
            context.getInput().holdMouse(1);context.waitTicks(2);context.takeScreenshot("obsidian-spear-forward-thrust");context.getInput().releaseMouse(1);
            world.getServer().waitFor(server->{var p=world.getConnection().getServerPlayer();return p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class,p.getBoundingBox().inflate(8)).stream().anyMatch(cow->cow.getHealth()<cow.getMaxHealth());});
        }
    }
}
