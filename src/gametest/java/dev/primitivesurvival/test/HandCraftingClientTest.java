package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.world.SurfaceResources;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class HandCraftingClientTest implements FabricClientGameTest {
    private int count(net.minecraft.server.level.ServerPlayer p, Item item) {
        return p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum() +
            dev.primitivesurvival.storage.MaterialPouch.get(p).items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    private void clickSlot(ClientGameTestContext context, int index, boolean shift) {
        context.runOnClient(client -> {
            var screen = (InventoryScreen)client.gui.screen();
            var slot = screen.getMenu().getSlot(index);
            var bounds = (ContainerScreenAccessor)screen;
            var event = new MouseButtonEvent(bounds.primitive$getLeft() + slot.x + 8, bounds.primitive$getTop() + slot.y + 8, new MouseButtonInfo(1, shift ? 1 : 0));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
        });
        context.waitTicks(6);
    }
    private void search(ClientGameTestContext context, String text) {
        context.runOnClient(client -> client.gui.screen().children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.EditBox)
            .map(w -> (net.minecraft.client.gui.components.EditBox)w).findFirst().orElseThrow().setValue(text));
    }
    @Override public void runTest(ClientGameTestContext context) {
        var reload = new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        context.runOnClient(client -> { client.options.languageCode = "en_us"; client.getLanguageManager().setSelected("en_us"); reload.set(client.reloadResourcePacks()); });
        context.waitFor(client -> reload.get().isDone() && client.gui.overlay() == null);
        try (var world = context.worldBuilder().adjustSettings(ui -> { ui.setName("Inventory Recipe Regression"); ui.setAllowCommands(true); }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();});
            context.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            context.waitFor(client->InventoryRecipeBook.get((InventoryScreen)client.gui.screen()).hasCatalog());
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();
                p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(1,new ItemStack(ModItems.GRANITE_PEBBLE));
                p.getInventory().setItem(2,new ItemStack(dev.primitivesurvival.world.Pines.LOG,2));p.inventoryMenu.broadcastChanges();});
            context.waitTicks(3);clickSlot(context,38,false);clickSlot(context,1,false);
            context.waitFor(client->client.player.inventoryMenu.getResultSlot().getItem().is(dev.primitivesurvival.world.Pines.PLANKS.asItem()));
            context.takeScreenshot("manual-pine-log-corner-planks-preview");clickSlot(context,0,true);
            world.getServer().waitFor(server->count(world.getConnection().getServerPlayer(),dev.primitivesurvival.world.Pines.PLANKS.asItem())==8);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();
                if(!p.inventoryMenu.getCraftSlots().isEmpty()||!p.inventoryMenu.getCarried().isEmpty()||p.getInventory().getItem(0).getDamageValue()!=2)throw new AssertionError("Manual network craft must consume two logs and wear tools exactly twice");
                p.getInventory().clearContent();((dev.primitivesurvival.crafting.SelectedRecipe)p.inventoryMenu).primitive$select("");p.inventoryMenu.broadcastChanges();});
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();
                p.getInventory().setItem(0,new ItemStack(ModItems.STONE_PEBBLE,2));
                p.getInventory().setItem(1,new ItemStack(ModItems.GRANITE_PEBBLE));
                p.getInventory().setItem(2,new ItemStack(ModItems.BRANCH,2));
                p.getInventory().setItem(3,new ItemStack(ModItems.ROPE,2));
                p.getInventory().setItem(4,new ItemStack(ModItems.STONE_KNIFE));
                dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(30,new ItemStack(ModItems.QUARTZITE_PEBBLE));
                p.inventoryMenu.broadcastChanges();
            });
            context.waitTicks(25);
            search(context,"Stone Hammer");
            String hammerLabel=context.computeOnClient(mc->new ItemStack(ModItems.STONE_HAMMER).getHoverName().getString());
            context.clickScreenButton(hammerLabel);
            context.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().getMaxDamage()==224);
            context.clickScreenButton(hammerLabel);
            context.waitTicks(6);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();var head=p.inventoryMenu.getCraftSlots().getItem(1);
                if(!head.is(ModItems.QUARTZITE_PEBBLE)||head.getCount()!=1)throw new AssertionError("A second click preserves the strongest available head");
            });
            context.takeScreenshot("2862-book-quartzite-hammer-preview");
            clickSlot(context,0,true);
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().getInventory().contains(stack->stack.is(ModItems.STONE_HAMMER)&&stack.getMaxDamage()==224));
            context.clickScreenButton(hammerLabel);
            context.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().getMaxDamage()==192);
            context.takeScreenshot("2862-book-granite-hammer-fallback");
            clickSlot(context,0,true);
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().getInventory().contains(stack->stack.is(ModItems.STONE_HAMMER)&&stack.getMaxDamage()==192));
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();});
            context.waitTicks(25);
            search(context,"Shield");context.clickScreenButton("Plank shield");
            world.getServer().waitFor(server->dev.primitivesurvival.crafting.HandCrafting.selected(world.getConnection().getServerPlayer()).equals("primitive_survival:shield"));
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();if(!p.getInventory().isEmpty()||!p.inventoryMenu.getResultSlot().getItem().isEmpty())throw new AssertionError("Universally unlocked recipe creates no materials or output without supplies");});
            context.waitTicks(5);context.takeScreenshot("all-recipes-unlocked-with-empty-inventory");context.setScreen(()->null);
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(ModItems.STONE_AXE));
                p.getInventory().setItem(1, new ItemStack(ModItems.THICK_BRANCH));
                p.getInventory().setItem(2, new ItemStack(Items.OAK_LOG, 6));
                p.getInventory().setItem(3, new ItemStack(ModItems.METAL_NAIL, 8));
                p.inventoryMenu.broadcastChanges();
            });
            context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            context.waitFor(client -> InventoryRecipeBook.get((InventoryScreen)client.gui.screen()).hasCatalog());
            world.getServer().runOnServer(server -> {
                var recipe = server.getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.RECIPE, net.minecraft.resources.Identifier.parse("primitive_survival:medium_branch_charcoal"))).orElseThrow();
                if (world.getConnection().getServerPlayer().awardRecipes(java.util.List.of(recipe)) != 1)
                    throw new AssertionError("Regression must send a new native recipe notification packet");
            });
            context.waitFor(client -> client.player.getRecipeBook().getCollections().stream().flatMap(c -> c.getRecipes().stream())
                .anyMatch(entry -> entry.display() instanceof net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay furnace &&
                    furnace.ingredient().resolveForFirstStack(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(client.level)).is(ModItems.BRANCH)));
            context.runOnClient(client -> {
                if (client.gui.toastManager().getToast(net.minecraft.client.gui.components.toasts.RecipeToast.class,
                    net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN) != null)
                    throw new AssertionError("Recipe unlocks must not create a toast, including native recipe packets");
            });
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer();
                if (p.inventoryMenu.getInputGridSlots().size() != 9 || !p.inventoryMenu.getCraftSlots().isEmpty()) throw new AssertionError("Inventory must start with an empty 3x3 grid");
            });
            search(context, "Oak Planks"); context.clickScreenButton("Planks");
            context.waitFor(client -> InventoryRecipeBook.get((InventoryScreen)client.gui.screen()).selected().equals("primitive_survival:oak_planks"));
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();
                if(!p.inventoryMenu.getCraftSlots().isEmpty()||!p.inventoryMenu.getResultSlot().getItem().isEmpty()||!p.getInventory().getItem(1).is(ModItems.THICK_BRANCH))
                    throw new AssertionError("The book rejects a large branch as the only hammer and keeps the branch");
                p.getInventory().setItem(4,new ItemStack(ModItems.STONE_HAMMER));
                p.inventoryMenu.broadcastChanges();
            });
            context.clickScreenButton("Planks");
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().inventoryMenu.getResultSlot().getItem().is(Items.OAK_PLANKS));
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer();
                if(p.inventoryMenu.getInputGridSlots().stream().noneMatch(slot->slot.getItem().is(Items.OAK_LOG)))
                    throw new AssertionError("Book selection must automatically move materials into the grid");
                if(p.getInventory().getItem(0).getDamageValue() != 0 || !p.getInventory().getItem(1).is(ModItems.THICK_BRANCH))
                    throw new AssertionError("Selecting a recipe must not wear tools");
            });
            context.takeScreenshot("inventory-planks-selected");
            search(context, "Oak Door"); context.clickScreenButton("Oak Door");
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().inventoryMenu.getResultSlot().getItem().is(Items.OAK_DOOR));
            context.waitTicks(6); context.takeScreenshot("inventory-door-same-grid");
            clickSlot(context, 0, true);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().contains(stack -> stack.is(Items.OAK_DOOR)));
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer();
                if (!p.getInventory().getItem(1).is(ModItems.THICK_BRANCH)||p.getInventory().getItem(4).getDamageValue()!=1)
                    throw new AssertionError("Crafting wears the real hammer and leaves the large branch alone");
                if (!p.inventoryMenu.getCraftSlots().isEmpty() ||
                    count(p, Items.OAK_LOG) != 4 || count(p, ModItems.METAL_NAIL) != 4)
                    throw new AssertionError("UI batch must consume exactly two logs and four nails");
                p.getInventory().setItem(1, new ItemStack(ModItems.GRANITE_PEBBLE));
                p.getInventory().setItem(4, ItemStack.EMPTY);
                p.inventoryMenu.broadcastChanges();
            });
            context.waitTicks(25);
            search(context, "Oak Planks"); context.clickScreenButton("Planks"); context.waitTicks(6);
            clickSlot(context, 0, false);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().inventoryMenu.getCarried().is(Items.OAK_PLANKS));
            clickSlot(context, 40, false); // Put cursor output in empty hotbar slot.
            search(context, "");
            context.getInput().resizeWindow(854, 480); context.waitTicks(12);
            context.takeScreenshot("inventory-3x3-small");
            context.runOnClient(client -> { client.options.languageCode = "ko_kr"; client.getLanguageManager().setSelected("ko_kr"); reload.set(client.reloadResourcePacks()); });
            context.waitFor(client -> reload.get().isDone() && client.gui.overlay() == null);
            context.runOnClient(client->{if(!new ItemStack(dev.primitivesurvival.world.Pines.LOG).getHoverName().getString().equals("소나무 원목"))throw new AssertionError("Pine log Korean name must be 소나무 원목");});
            context.waitTicks(25); context.takeScreenshot("inventory-3x3-korean");
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); p.inventoryMenu.getCraftSlots().clearContent();
                for(int i = 0; i < 9; i++) p.inventoryMenu.getCraftSlots().setItem(i, new ItemStack(ModItems.METAL_NAIL));
                p.inventoryMenu.broadcastChanges();
            });
            context.waitTicks(6);
            context.runOnClient(client -> client.player.closeContainer());
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().inventoryMenu.getCraftSlots().isEmpty());
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer();
                if(p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(ModItems.METAL_NAIL)).mapToInt(ItemStack::getCount).sum() +
                    dev.primitivesurvival.storage.MaterialPouch.get(p).items.stream().filter(s -> s.is(ModItems.METAL_NAIL)).mapToInt(ItemStack::getCount).sum() != 13)
                    throw new AssertionError("Closing inventory must return all nine grid stacks");
                if(!dev.primitivesurvival.crafting.HandCrafting.selected(p).isEmpty()) throw new AssertionError("Closing clears selected recipe");
            });
        }
        try (var world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> {
            ui.setName("Natural Surface Resource Regression"); ui.setSeed("2632026");
            ui.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL); ui.setAllowCommands(false);
        }).create()) {
            world.getConnection().waitForChunksDownload();
            world.getServer().runOnServer(server -> {
                var p = world.getConnection().getServerPlayer(); var level = p.level();
                var forest = level.findClosestBiome3d(b -> b.is(net.minecraft.tags.BiomeTags.IS_FOREST), p.blockPosition(), 2048, 32, 64);
                if (forest == null) throw new AssertionError("Regression seed must have a forest");
                var center = forest.getFirst();
                for (int cx = (center.getX() - 64) >> 4; cx <= (center.getX() + 64) >> 4; cx++)
                    for (int cz = (center.getZ() - 64) >> 4; cz <= (center.getZ() + 64) >> 4; cz++) level.getChunk(cx, cz);
                java.util.Map<net.minecraft.world.level.block.Block, Integer> found = new java.util.HashMap<>();
                for(int x = center.getX() - 64; x <= center.getX() + 64; x++) for(int z = center.getZ() - 64; z <= center.getZ() + 64; z++) {
                    if (!level.hasChunkAt(new net.minecraft.core.BlockPos(x, 64, z))) continue;
                    int height = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                    for(int y = height - 1; y >= height - 26; y--) {
                        var block = level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).getBlock();
                        if(block instanceof dev.primitivesurvival.world.PebbleBlock) found.merge(block, 1, Integer::sum);
                    }
                }
                PrimitiveSurvival.LOGGER.info("Natural forest resources at {}: {}", center, found);
                for(var block : new net.minecraft.world.level.block.Block[]{SurfaceResources.CHERT, SurfaceResources.SMALL_BRANCH, SurfaceResources.MEDIUM_BRANCH, SurfaceResources.LARGE_BRANCH, SurfaceResources.DRY_PLANT})
                    if(found.getOrDefault(block, 0) == 0) throw new AssertionError("Missing naturally generated resource: " + block);
            });
        }
    }
}
