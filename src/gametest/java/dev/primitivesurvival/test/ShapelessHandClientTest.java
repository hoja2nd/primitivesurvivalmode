package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

/** Native inventory mouse clicks: arbitrary cells, real outputs, components and ordinary book batches. */
public final class ShapelessHandClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void click(ClientGameTestContext c,int index,boolean shift){
        c.runOnClient(mc -> {
            var screen=(InventoryScreen)mc.gui.screen();var slot=screen.getMenu().getSlot(index);var bounds=(ContainerScreenAccessor)screen;
            var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,shift?1:0));
            screen.mouseClicked(event,false);screen.mouseReleased(event);
        });c.waitTicks(3);
    }
    private static void move(ClientGameTestContext c,int inventory,int grid){
        click(c,36+inventory,false);
        var slot=new java.util.concurrent.atomic.AtomicInteger();
        c.runOnClient(mc->slot.set(mc.player.inventoryMenu.getInputGridSlots().get(grid).index));
        click(c,slot.get(),false);
    }
    private static void reset(ServerPlayer p){p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();}
    private static void preview(ClientGameTestContext c,Item item){c.waitFor(mc -> mc.player.inventoryMenu.getResultSlot().getItem().is(item));}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Free placement hand crafting");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);reset(p);p.getInventory().setItem(0,new ItemStack(ModItems.PLANT_FIBER,3));p.getInventory().setItem(2,new ItemStack(ModItems.BOW_DRILL));p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
            move(c,0,8);preview(c,ModItems.ROPE);c.takeScreenshot("one-material-stack-in-bottom-right-cell");click(c,0,false);click(c,39,false);
            server.accept(p->check(p.getInventory().getItem(3).is(ModItems.ROPE)&&p.inventoryMenu.getCraftSlots().isEmpty(),"Actual corner stack consumes three fibers and yields one rope"));

            server.accept(p->{reset(p);p.getInventory().setItem(0,new ItemStack(BrewingItems.SPIRIT));p.getInventory().setItem(1,new ItemStack(BrewingItems.TEA));p.inventoryMenu.broadcastChanges();});c.waitTicks(3);
            move(c,0,8);move(c,1,0);preview(c,BrewingItems.STIMULANT);c.takeScreenshot("spirit-and-tea-in-reversed-opposite-corners");click(c,0,false);click(c,39,false);
            server.accept(p->check(p.getInventory().getItem(3).get(ModComponents.HERBAL_DOSE).herbs().equals(List.of("tea"))&&p.inventoryMenu.getCraftSlots().isEmpty(),"Manual arbitrary pair retains the exact single herb dose"));

            server.accept(p->{reset(p);var items=new Item[]{BrewingItems.SPIRIT,BrewingItems.CHILI,BrewingItems.TEA,BrewingItems.COCA};for(int i=0;i<4;i++)p.getInventory().setItem(i,new ItemStack(items[i]));p.inventoryMenu.broadcastChanges();});c.waitTicks(3);
            move(c,0,6);move(c,1,2);move(c,2,0);move(c,3,8);preview(c,BrewingItems.STIMULANT);c.takeScreenshot("three-herb-infusion-scattered-across-all-corners");click(c,0,false);click(c,39,false);
            server.accept(p->check(p.getInventory().getItem(3).get(ModComponents.HERBAL_DOSE).herbs().equals(List.of("chili","tea","coca")),"Mixed infusion keeps all three herbs"));

            server.accept(p->{reset(p);var a=new ItemStack(BrewingItems.STIMULANT);a.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("chili")));var b=new ItemStack(BrewingItems.RESTORATIVE);b.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("ginseng","willow","reishi")));p.getInventory().setItem(0,a);p.getInventory().setItem(1,b);p.inventoryMenu.broadcastChanges();});c.waitTicks(3);
            move(c,0,8);move(c,1,1);c.waitTicks(5);c.runOnClient(mc->check(mc.player.inventoryMenu.getResultSlot().getItem().isEmpty(),"Partial blend never previews an ultimate at arbitrary cells"));c.takeScreenshot("partial-blend-rejected-away-from-reference-cells");
            server.accept(p->{p.inventoryMenu.getCraftSlots().getItem(8).set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("chili","tea","coca")));dev.primitivesurvival.crafting.HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});preview(c,BrewingItems.ULTIMATE);click(c,0,false);click(c,39,false);
            server.accept(p->check(p.getInventory().getItem(3).get(ModComponents.HERBAL_DOSE).herbs().size()==6&&p.getInventory().getItem(3).get(ModComponents.HERBAL_DOSE).effects().size()==6,"Two full moved blends produce exactly six effects"));

            server.accept(p->{reset(p);var axe=new ItemStack(ModItems.STONE_AXE);axe.setDamageValue(7);axe.set(DataComponents.CUSTOM_NAME,Component.literal("모서리 도끼"));p.getInventory().setItem(0,axe);p.getInventory().setItem(1,new ItemStack(ModItems.RESIN,2));p.inventoryMenu.broadcastChanges();});c.waitTicks(3);
            move(c,0,2);move(c,1,6);c.waitTicks(5);c.runOnClient(mc->check(mc.player.inventoryMenu.getResultSlot().getItem().isEmpty(),"Retired coating never produces a preview"));c.takeScreenshot("retired-resin-coating-has-no-result");
            server.accept(p->check(p.inventoryMenu.getCraftSlots().getItem(6).getCount()==2&&p.inventoryMenu.getCraftSlots().getItem(2).getDamageValue()==7,"Retired coating preserves original resources"));

            server.accept(p->{reset(p);p.getInventory().setItem(0,new ItemStack(ModItems.PLANT_FIBER,6));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);
            c.runOnClient(mc->mc.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("밧줄"));
            c.clickScreenButton("밧줄");c.clickScreenButton("밧줄");preview(c,ModItems.ROPE);click(c,0,true);
            server.accept(p->check(p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.ROPE)).mapToInt(ItemStack::getCount).sum()==2&&p.inventoryMenu.getCraftSlots().isEmpty(),"Book autofill and Shift batch remain functional"));
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SHAPELESS_HAND_CLIENT_OK singleStack=true reversedPair=true mixedHerbs=true partialRejected=true ultimateSix=true coatingState=true bookBatch=true nativeMouse=true");
    }
}
