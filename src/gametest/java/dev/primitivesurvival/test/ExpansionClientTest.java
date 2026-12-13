package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.furnace.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.*;

public final class ExpansionClientTest implements FabricClientGameTest {
    private void clickSlot(ClientGameTestContext context, int index, boolean shift) {
        context.runOnClient(client -> {
            var screen = (AbstractContainerScreen<?>)client.gui.screen();
            var slot = screen.getMenu().getSlot(index);
            var bounds = (ContainerScreenAccessor)screen;
            var event = new MouseButtonEvent(bounds.primitive$getLeft() + slot.x + 8, bounds.primitive$getTop() + slot.y + 8, new MouseButtonInfo(1, shift ? 1 : 0));
            screen.mouseClicked(event, false); screen.mouseReleased(event);
        });
        context.waitTicks(6);
    }
    private void search(ClientGameTestContext context, String text) {
        context.runOnClient(client -> client.gui.screen().children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.EditBox)
            .map(w -> (net.minecraft.client.gui.components.EditBox)w).findFirst().orElseThrow().setValue(text));
    }
    private void tabWithoutCursorJump(ClientGameTestContext context,String label,Class<?> target){
        var cursor=new java.util.concurrent.atomic.AtomicReference<double[]>();
        context.runOnClient(client->{
            var screen=client.gui.screen();var button=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().equals(label)).map(w->(net.minecraft.client.gui.components.Button)w).findFirst().orElseThrow();
            double x=button.getX()+button.getWidth()*.5,y=button.getY()+button.getHeight()*.5;
            double px=x*client.getWindow().getScreenWidth()/screen.width,py=y*client.getWindow().getScreenHeight()/screen.height;cursor.set(new double[]{px,py});
            com.mojang.blaze3d.platform.InputConstants.releaseMouse(client.getWindow(),px,py);client.mouseHandler.onMove(client.getWindow().handle(),px,py,0,0);
            var event=new MouseButtonEvent(x,y,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);
        });
        context.waitFor(c->target.isInstance(c.gui.screen()));context.waitTicks(3);
        context.runOnClient(c->{if(Math.abs(c.mouseHandler.xpos()-cursor.get()[0])>1||Math.abs(c.mouseHandler.ypos()-cursor.get()[1])>1)throw new AssertionError("Switching "+label+" must preserve cursor: expected "+java.util.Arrays.toString(cursor.get())+" actual "+c.mouseHandler.xpos()+","+c.mouseHandler.ypos());});
    }
    @Override public void runTest(ClientGameTestContext context) {
        var reload = new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        context.runOnClient(client -> { client.options.languageCode = "en_us"; client.getLanguageManager().setSelected("en_us"); reload.set(client.reloadResourcePacks()); });
        context.waitFor(client -> reload.get().isDone() && client.gui.overlay() == null);
        try(var world = context.worldBuilder().adjustSettings(ui -> { ui.setName("Pouch and Furnace Regression"); ui.setAllowCommands(true); }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
                var bag = MaterialPouch.get(p); bag.clearContent();
                bag.setItem(0, new ItemStack(ModItems.BRANCH, 4)); bag.setItem(1, new ItemStack(ModItems.ROPE, 2));
                bag.setItem(2, new ItemStack(Items.OAK_PLANKS, 4)); bag.setItem(3, new ItemStack(ModItems.GRANITE_PEBBLE, 16));
                p.inventoryMenu.broadcastChanges();
            });
            context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            context.waitFor(client -> InventoryRecipeBook.get((InventoryScreen)client.gui.screen()).hasCatalog());
            search(context, "Bow Drill"); context.clickScreenButton("Bow Drill"); context.waitTicks(6);
            context.clickScreenButton("Bow Drill"); context.waitTicks(6);
            context.takeScreenshot("inventory-bow-drill-batch"); clickSlot(context, 0, true);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().getNonEquipmentItems().stream().filter(s -> s.is(ModItems.BOW_DRILL)).count() == 2);
            var normalBounds = new java.util.concurrent.atomic.AtomicReference<int[]>();
            context.runOnClient(client -> { var a = (ContainerScreenAccessor)client.gui.screen(); normalBounds.set(new int[]{a.primitive$getLeft(), a.primitive$getTop(), a.primitive$getWidth(), a.primitive$getHeight()}); });
            // Pick an ordinary non-material item, then put it directly on the pouch icon.
            world.getServer().runOnServer(server -> { var p = world.getConnection().getServerPlayer(); p.getInventory().setItem(8, new ItemStack(Items.DIAMOND_CHESTPLATE)); p.inventoryMenu.broadcastChanges(); });
            context.waitTicks(6); clickSlot(context, 44, false);
            context.runOnClient(client -> { if(!client.player.inventoryMenu.getCarried().is(Items.DIAMOND_CHESTPLATE)) throw new AssertionError("Icon deposit test must first pick the intended hotbar item"); });
            context.clickScreenButton("Materials"); context.waitTicks(6);
            context.runOnClient(client -> { if(!(client.gui.screen() instanceof InventoryScreen) || !client.player.inventoryMenu.getCarried().isEmpty()) throw new AssertionError("Pouch icon must deposit cursor items without opening or dropping them"); });
            world.getServer().runOnServer(server -> { if(!MaterialPouch.get(world.getConnection().getServerPlayer()).items.stream().anyMatch(s -> s.is(Items.DIAMOND_CHESTPLATE))) throw new AssertionError("Pouch accepts any item"); });
            tabWithoutCursorJump(context,"Materials",MaterialPouchScreen.class);
            context.runOnClient(client -> { var a = (ContainerScreenAccessor)client.gui.screen(); if(!java.util.Arrays.equals(normalBounds.get(), new int[]{a.primitive$getLeft(), a.primitive$getTop(), a.primitive$getWidth(), a.primitive$getHeight()})) throw new AssertionError("Pouch must use the same frame bounds as ordinary inventory"); });
            world.getServer().runOnServer(server -> { var p = world.getConnection().getServerPlayer(); MaterialPouch.get(p).setItem(53, new ItemStack(Items.DIAMOND, 7)); p.containerMenu.broadcastChanges(); });
            context.clickScreenButton("2"); context.waitFor(client -> ((MaterialPouchScreen)client.gui.screen()).getMenu().page() == 1);
            context.waitTicks(10); context.takeScreenshot("material-pouch-page-two");
            clickSlot(context, 53, true);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().contains(s -> s.is(Items.DIAMOND) && s.getCount() == 7));
            context.clickScreenButton("1"); context.waitFor(client -> ((MaterialPouchScreen)client.gui.screen()).getMenu().page() == 0);
            context.takeScreenshot("material-pouch-54-slots");
            tabWithoutCursorJump(context,"Inventory",InventoryScreen.class);
            context.runOnClient(client -> client.player.closeContainer()); context.waitTicks(6);
            var position = new java.util.concurrent.atomic.AtomicReference<BlockPos>();
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); var pos = p.blockPosition().offset(2,0,0); position.set(pos);
                var bag = MaterialPouch.get(p); bag.clearContent();
                bag.setItem(0, new ItemStack(Items.CLAY_BALL, 4)); bag.setItem(1, new ItemStack(Items.COAL));
                bag.setItem(2, new ItemStack(ModItems.SMALL_BRANCH, 3)); bag.setItem(53, new ItemStack(ModItems.EMBER));
                p.level().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
                p.level().getBlockState(pos).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            });
            context.waitFor(client -> client.gui.screen() instanceof PrimitiveFurnaceScreen && InventoryRecipeBook.get((PrimitiveFurnaceScreen)client.gui.screen()).hasCatalog());
            search(context, "Brick"); context.clickScreenButton("Brick"); context.waitTicks(6); context.clickScreenButton("Brick"); context.waitTicks(6);
            context.clickScreenButton("Materials");
            context.waitFor(client -> ((FurnaceInventoryMenu) client.player.containerMenu).inventoryView() == 1);
            clickSlot(context, 49, true);
            clickSlot(context, 50, true);
            context.clickScreenButton("2");
            context.waitFor(client -> ((FurnaceInventoryMenu) client.player.containerMenu).inventoryView() == 2);
            clickSlot(context, 101, false);
            clickSlot(context, 4, false);
            context.clickScreenButton("Inventory");
            context.waitFor(client -> ((FurnaceInventoryMenu) client.player.containerMenu).inventoryView() == 0);
            world.getServer().waitFor(server -> PrimitiveFurnaces.burning((FurnaceBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(position.get())));
            context.waitTicks(10); context.takeScreenshot("furnace-book-ten-fuels");
            clickSlot(context, 4, false);
            world.getServer().waitFor(server -> Embers.is(world.getConnection().getServerPlayer().containerMenu.getCarried()));
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); var furnace = (FurnaceBlockEntity)p.level().getBlockEntity(position.get());
                if(!Embers.is(furnace.getItem(4)) || furnace.getItem(4).has(ModComponents.EMBER_DEADLINE) || !p.containerMenu.getCarried().has(ModComponents.EMBER_DEADLINE))
                    throw new AssertionError("Lit ember click must copy a decaying ember and retain the maintained source");
                var offhand = new ItemStack(ModItems.EMBER); Embers.resume(offhand, p.level());
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, offhand);
            });
            context.takeScreenshot("furnace-ember-copy"); context.waitTicks(410);
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); var furnace = (FurnaceBlockEntity)p.level().getBlockEntity(position.get());
                if(!p.containerMenu.getCarried().isEmpty() || !Embers.is(furnace.getItem(4))) throw new AssertionError("Copied ember must expire after 20 seconds while source remains");
                if(!p.getOffhandItem().isEmpty()) throw new AssertionError("Ember in offhand must expire too");
                if(!furnace.getItem(2).is(Items.BRICK) || furnace.getItem(2).getCount() != 2) throw new AssertionError("Furnace must cook the queued batch");
            });
            clickSlot(context, 1, true);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().getNonEquipmentItems().stream().filter(s -> s.is(Items.BRICK)).mapToInt(ItemStack::getCount).sum() == 2);
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer();
                if(!p.getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, net.minecraft.resources.Identifier.parse("minecraft:brick"))))
                    throw new AssertionError("Taking furnace results must preserve native recipe/experience award path");
            });
            context.getInput().resizeWindow(854, 480);
            context.runOnClient(client -> { client.options.languageCode = "ko_kr"; client.getLanguageManager().setSelected("ko_kr"); reload.set(client.reloadResourcePacks()); });
            context.waitFor(client -> reload.get().isDone() && client.gui.overlay() == null);
            context.waitTicks(12); context.takeScreenshot("furnace-korean-small");
            context.clickScreenButton("재료 주머니"); context.waitFor(client -> client.gui.screen() instanceof PrimitiveFurnaceScreen furnace && furnace.getMenu().inventoryView() == 1);
            context.waitTicks(12); context.takeScreenshot("material-pouch-korean-small");
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer();
                p.level().getGameRules().set(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY, false, server);
                p.die(p.damageSources().generic());
                if(!MaterialPouch.get(p).isEmpty()) throw new AssertionError("Real connected-player death must drop the pouch");
            });
        }
    }
}
