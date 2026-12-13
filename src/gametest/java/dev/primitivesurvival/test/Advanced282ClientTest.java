package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Advanced282ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static final BlockPos HEAD=new BlockPos(0,221,0),GLASS=new BlockPos(4,221,0),ORE=new BlockPos(8,221,0);
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    private static DistillerBlockEntity retort(ServerPlayer p){return (DistillerBlockEntity)p.level().getBlockEntity(ORE.above());}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void inv(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());}
    private static void take(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=mc.gui.screen();var b=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(index);var event=new MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);}
    private static void hearth(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,BlockPos at){server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Advanced requested processing282");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);for(int x=-3;x<=13;x++)for(int z=-3;z<=8;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(6.5,221,5.5);Recipe282Cases.reset(p);p.getInventory().add(new ItemStack(ModItems.LIMESTONE_PEBBLE));});
            var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");mc.options.languageCode="ko_kr";reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
            inv(c);c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(P+"limestone_pebble_powder"));c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Minerals.LIMESTONE_POWDER));c.takeScreenshot("282-limestone-pebble-hand-powder-no-tool");take(c,0);close(c);
            server.accept(p->{Recipe282Cases.reset(p);for(String id:new String[]{"minecraft:sand","minecraft:red_sand",P+"black_sand",P+"ash",P+"limestone_powder"})p.getInventory().add(new ItemStack(RecipeCatalog.item(id)));p.inventoryMenu.broadcastChanges();});inv(c);c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(P+"glass_batch"));c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Minerals.GLASS_BATCH));c.takeScreenshot("282-three-different-sands-mixed-glass-batch");take(c,0);close(c);
            server.accept(p->{Recipe282Cases.reset(p);p.getInventory().add(PotBrews.create("water"));p.getInventory().add(new ItemStack(BrewingItems.MALT,8));p.getInventory().add(new ItemStack(Items.HONEY_BOTTLE,8));p.inventoryMenu.broadcastChanges();});inv(c);
            c.runOnClient(mc->{try{var book=InventoryRecipeBook.get((InventoryScreen)mc.gui.screen());var f=InventoryRecipeBook.class.getDeclaredField("recipes");f.setAccessible(true);var rows=(com.google.gson.JsonArray)f.get(book);var detail=InventoryRecipeBook.class.getDeclaredMethod("details",com.google.gson.JsonObject.class);detail.setAccessible(true);for(var pair:Map.of("prepare_beer_pot","발효 중인 에머밀 맥주","prepare_mead_pot","발효 중인 벌꿀주").entrySet()){var row=rows.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).filter(j->j.get("id").getAsString().equals(P+"brewing/"+pair.getKey())).findFirst().orElseThrow();check(detail.invoke(book,row).equals(pair.getValue()),"Actual synchronized brewing tooltip uses the stage/recipe label");}var search=InventoryRecipeBook.class.getDeclaredField("search");search.setAccessible(true);((EditBox)search.get(book)).setValue("발효 중인");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});c.waitTicks(4);c.takeScreenshot("282-fermenting-beer-and-mead-book-names");close(c);
            server.accept(p->{Recipe282Cases.reset(p);p.getInventory().add(new ItemStack(Items.IRON_INGOT,2));p.getInventory().add(new ItemStack(ModItems.IRON_HAMMER));p.getInventory().add(new ItemStack(Minerals.GLASS_BATCH,9));p.getInventory().add(new ItemStack(Minerals.CINNABAR));for(var at:new BlockPos[]{HEAD,GLASS,ORE}){p.level().setBlock(at,Facilities.BLOCKS[at==HEAD?Facilities.SMALL:Facilities.LARGE].defaultBlockState(),3);be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,4));}p.level().setBlock(ORE.above(),Distiller.BLOCK.defaultBlockState(),3);retort(p).setItem(DistillerBlockEntity.BOTTLE,new ItemStack(Items.GLASS_BOTTLE));p.inventoryMenu.broadcastChanges();});
            hearth(c,server,HEAD);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(P+"iron_spear_head"));
            c.waitFor(mc->{var input=mc.player.containerMenu.getSlot(4).getItem();return input.is(Items.IRON_INGOT)&&input.getCount()==1;});
            c.takeScreenshot("2866-one-ingot-heating-to-spearhead");close(c);
            hearth(c,server,GLASS);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(P+"glass"));c.waitTicks(8);server.accept(p->{for(int i=0;i<9;i++)check(be(p,GLASS).getItem(i).is(Minerals.GLASS_BATCH)&&be(p,GLASS).getItem(i).getCount()==1,"Actual book fills each of nine glass-batch cells");});c.takeScreenshot("282-nine-cell-glass-block-recipe");close(c);
            hearth(c,server,ORE);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(P+"distill_mercury"));c.waitTicks(8);close(c);world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),ORE).progress>60);
            c.getInput().lookAt(ORE.above());c.waitTicks(8);c.takeScreenshot("282-fired-clay-metal-retort-running-with-bottle");
            world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),HEAD).getItem(9).is(ModItems.IRON_SPEAR_HEAD));server.accept(p->p.teleportTo(2.5,221,2.5));hearth(c,server,HEAD);c.takeScreenshot("282-heated-iron-spearhead-result");take(c,9);
            c.runOnClient(mc->{
                var menu=mc.player.containerMenu;
                var pickup=net.minecraft.world.inventory.ContainerInput.PICKUP;
                int ingotSlot=menu.slots.stream().filter(slot->slot.container==mc.player.getInventory()&&slot.getItem().is(Items.IRON_INGOT)).findFirst().orElseThrow().index;
                check(menu.getCarried().isEmpty(), "The manually inserted ingot starts in the inventory");
                mc.gameMode.handleContainerInput(menu.containerId,ingotSlot,0,pickup,mc.player);
                mc.gameMode.handleContainerInput(menu.containerId,4,1,pickup,mc.player);
            });
            var plate=RecipeCatalog.item(P+"iron_plate");
            c.waitTicks(8);
            server.accept(p->{
                var hearth=be(p,HEAD);
                check(hearth.getItem(4).is(Items.IRON_INGOT)&&hearth.getItem(9).isEmpty()&&hearth.selected.equals(P+"iron_plates")&&hearth.progress>0,
                    "Manual click starts the plate recipe: material="+hearth.getItem(4)+" output="+hearth.getItem(9)+" recipe="+hearth.selected+" progress="+hearth.progress+" burn="+hearth.burn);
            });
            world.getServer().waitFor(s->{var output=be(world.getConnection().getServerPlayer(),HEAD).getItem(9);return output.is(plate)&&output.getCount()==4;},400);
            c.waitFor(mc->{var output=mc.player.containerMenu.getSlot(9).getItem();return output.is(plate)&&output.getCount()==4;});
            c.takeScreenshot("2866-loose-ingot-makes-four-plates");take(c,9);close(c);
            world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),GLASS).getItem(9).is(Items.GLASS));hearth(c,server,GLASS);server.accept(p->check(be(p,GLASS).getItem(9).getCount()==1,"Nine batch units make exactly one glass block"));c.takeScreenshot("282-nine-batch-one-glass-block-result");take(c,9);close(c);
            world.getServer().waitFor(s->retort(world.getConnection().getServerPlayer()).getItem(DistillerBlockEntity.OUTPUT).is(Minerals.MERCURY_BOTTLE));server.accept(p->{check(p.getInventory().add(retort(p).removeItemNoUpdate(DistillerBlockEntity.OUTPUT)),"Working clay retort output is collected");p.getInventory().add(new ItemStack(RecipeCatalog.item(P+"cooked_pufferfish")));p.getInventory().add(new ItemStack(RecipeCatalog.item(P+"roasted_pumpkin")));p.inventoryMenu.broadcastChanges();});inv(c);c.waitTicks(4);c.takeScreenshot("282-spearhead-glass-cooked-eyes-and-seed-colors");close(c);
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(Item item:new Item[]{ModItems.IRON_SPEAR_HEAD,Items.GLASS,Minerals.MERCURY_BOTTLE})check(p.getInventory().getNonEquipmentItems().stream().filter(stack->stack.is(item)).mapToInt(ItemStack::getCount).sum()==1,"New material, glass and working distillate survive real disk reopen");});c.getInput().lookAt(ORE.above());c.waitTicks(4);c.takeScreenshot("282-clay-retort-and-new-materials-after-reopen");if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader pack enabled");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});}
        PrimitiveSurvival.LOGGER.info("ADVANCED282_CLIENT_OK limestonePebble=true mixedSand3=true fermentedBookNames2=true ingotHeated=true looseIngotFourPlates=true nineBatchOneGlass=true actualCollectClicks=true clayRetortActuallyDistills=true seedAndEyeArt=true diskReopen=true");
    }
}
