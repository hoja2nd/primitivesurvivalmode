package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.world.*;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class PanningRevisionClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static int count(net.minecraft.server.level.ServerPlayer p,Item item){
        int n=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
        for(int i=0;i<9;i++)if(p.inventoryMenu.getCraftSlots().getItem(i).is(item))n+=p.inventoryMenu.getCraftSlots().getItem(i).getCount();return n;
    }
    private static void clickResult(ClientGameTestContext context){
        context.runOnClient(c->{var screen=(InventoryScreen)c.gui.screen();var bounds=(ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(0);
            var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});
        context.waitTicks(6);
    }
    @Override public void runTest(ClientGameTestContext context){
        try(var world=context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui->{ui.setName("Panning and natural gold regression");ui.setSeed("2632026");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksDownload();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                p.getInventory().setItem(0,new ItemStack(ModItems.UNFIRED_SAND_SEPARATOR));p.getInventory().setItem(1,new ItemStack(Items.SAND,3));
                p.getInventory().setItem(9,new ItemStack(ModItems.PLACER_GOLD));p.getInventory().setItem(10,new ItemStack(Items.GOLD_NUGGET));
                var at=p.blockPosition().above(20);for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                    p.level().setBlock(at.offset(x,-1,z),Blocks.DIRT.defaultBlockState(),2);p.level().setBlock(at.offset(x,0,z),Blocks.WATER.defaultBlockState(),2);
                    for(int y=1;y<=3;y++)p.level().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                p.teleportTo(at.getX()+.5,at.getY()+.1,at.getZ()+.5);p.inventoryMenu.broadcastChanges();});
            context.waitTicks(15);
            context.getInput().holdMouse(3);context.waitTicks(20);context.getInput().releaseMouse(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(!p.isUsingItem()&&count(p,Items.SAND)==3,"Real mouse use of unfired clay has no effect");p.getInventory().setItem(9,new ItemStack(ModItems.UNFIRED_SAND_SEPARATOR));p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.SAND_SEPARATOR));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getMainHandItem().is(ModItems.SAND_SEPARATOR));context.waitTicks(15);
            context.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));context.waitTicks(3);context.takeScreenshot("panning-unfired-and-fired-distinct-native32-icons");context.setScreen(()->null);
            context.getInput().holdMouse(3);context.waitFor(c->c.player.isUsingItem());context.waitTicks(6);context.takeScreenshot("panning-slow-shake-first-person-phase-a");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(count(p,Items.SAND)==3&&p.getMainHandItem().getDamageValue()==0,"Before two seconds no cost or payout is committed");});
            context.waitTicks(8);context.takeScreenshot("panning-slow-shake-first-person-phase-b");
            context.runOnClient(c->c.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));context.waitTicks(2);context.takeScreenshot("panning-slow-shake-third-person-arm");context.runOnClient(c->c.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().getMainHandItem().getDamageValue()==1);context.getInput().releaseMouse(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(count(p,Items.SAND)==2&&p.getMainHandItem().getDamageValue()==1,"Actual forty-tick mouse action consumes exactly one sand and one wear");
                check(RecipeKnowledge.known(p).contains("primitive_survival:hearth/primitive_survival/sand_separator_firing"),"Separator firing is automatically in the recipe book");});
            context.waitTicks(5);context.takeScreenshot("panning-completed-drop-or-empty-result");
            context.getInput().holdMouse(3);context.waitTicks(12);context.getInput().releaseMouse(3);context.waitTicks(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(count(p,Items.SAND)==2&&p.getMainHandItem().getDamageValue()==1,"Actual early release cancels without another cost");});
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var level=p.level();
                var gold=Geology.rules().stream().filter(r->r.id().equals("minecraft:gold_ore")).toList();check(gold.size()==1,"Exactly one gold vein rule");
                int ores=0,generated=0;BlockPos found=null;
                outer:for(int x0=4096;x0<4352;x0+=16)for(int z0=4096;z0<4352;z0+=16){
                    if(GeologyPlan.veins(level.getSeed(),x0,z0,gold).isEmpty())continue;
                    var chunk=level.getChunk(x0>>4,z0>>4);generated++;
                    for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++)for(int y=-54;y<=24;y++){
                        var at=new BlockPos(x,y,z);if(chunk.getBlockState(at).is(Blocks.GOLD_ORE)){ores++;found=at;}}
                    if(ores>0)break outer;
                }
                check(ores>0,"New normal-world chunks naturally contain intended gold ore");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_PANNING_CLIENT durationTicks=40 actualMouseShake=true cancellation=true unfiredInert=true sandConsumed=1 separatorWear=1 firingKnown=true naturalGold={} found={} generatedChunks={}",ores,found,generated);
            });
        }
    }
}
