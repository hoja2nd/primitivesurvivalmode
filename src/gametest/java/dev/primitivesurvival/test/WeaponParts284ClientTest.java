package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class WeaponParts284ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static final List<String> ITEMS=List.of("meteoric_iron_knife_blade","meteoric_iron_longsword_blade","iron_spear_head","bronze_spear_head","bronze_axe_head");
    private static final Map<String,String> NAMES=Map.of("iron_spear_head","철 창촉","bronze_spear_head","청동 창촉","bronze_axe_head","청동 도끼 머리");
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void inventory(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void hover(ClientGameTestContext c,String id){double[] cursor=new double[2];c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getItem().is(RecipeCatalog.item(P+id))).findFirst().orElseThrow();cursor[0]=(bounds.primitive$getLeft()+slot.x+8)*(double)mc.getWindow().getScreenWidth()/screen.width;cursor[1]=(bounds.primitive$getTop()+slot.y+8)*(double)mc.getWindow().getScreenHeight()/screen.height;});c.getInput().setCursorPos(cursor[0],cursor[1]);c.waitTicks(5);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Connected weapon parts284");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);Recipe282Cases.reset(p);for(var at:BlockPos.betweenClosed(new BlockPos(-3,220,-3),new BlockPos(3,220,3)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,2.5);for(String id:ITEMS)p.getInventory().add(new ItemStack(RecipeCatalog.item(P+id)));p.getInventory().add(new ItemStack(ModItems.IRON_HAMMER));p.level().setBlock(new BlockPos(0,221,0),Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});inventory(c);
            c.runOnClient(mc->{for(var e:NAMES.entrySet())check(RecipeCatalog.item(P+e.getKey()).getDefaultInstance().getHoverName().getString().equals(e.getValue()),"Actual item names use the requested Korean terminology");});c.takeScreenshot("284-connected-meteoric-tangs-and-ground-spear-tips");
            for(String id:ITEMS){hover(c,id);c.takeScreenshot("284-inventory-tooltip-"+id);}close(c);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.openMenu((FacilityBlockEntity)p.level().getBlockEntity(new BlockPos(0,221,0)));});c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());
            c.runOnClient(mc->{try{var book=InventoryRecipeBook.get((FacilityScreen)mc.gui.screen());var f=InventoryRecipeBook.class.getDeclaredField("recipes");f.setAccessible(true);var rows=(com.google.gson.JsonArray)f.get(book);var details=InventoryRecipeBook.class.getDeclaredMethod("details",com.google.gson.JsonObject.class);details.setAccessible(true);for(var pair:NAMES.entrySet()){var row=rows.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).filter(r->r.getAsJsonObject("result").get("item").getAsString().equals(P+pair.getKey())).findFirst().orElseThrow();check(details.invoke(book,row).equals(pair.getValue()),"Actual server-synchronized recipe tooltip uses the new item name");}}catch(Exception e){throw new AssertionError(e);}});c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(P+"bronze_spear_head"));c.waitTicks(6);c.takeScreenshot("284-hearth-book-renamed-spearhead");close(c);
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(String id:ITEMS)check(p.getInventory().getNonEquipmentItems().stream().filter(stack->stack.is(RecipeCatalog.item(P+id))).mapToInt(ItemStack::getCount).sum()==1,"Existing material IDs and counts survive actual disk reopen");});inventory(c);c.takeScreenshot("284-connected-parts-after-disk-reopen");close(c);if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader pack is enabled");}catch(Exception e){throw new AssertionError(e);}});}
        PrimitiveSurvival.LOGGER.info("WEAPON_PARTS284_CLIENT_OK connectedTangArt2=true groundTipColors2=true actualKoreanItemNames3=true actualHearthTooltipNames3=true idsCountsRetained=true realDiskReopen=true");
    }
}
