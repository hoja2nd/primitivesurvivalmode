package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

/** Verify the actual received catalog, visible pages/filters and native server-owned result click. */
public final class RecipeBookOrderClientTest implements FabricClientGameTest {
    private static void check(boolean yes, String why) { if (!yes) throw new AssertionError(why); }
    private static List<String> cards(InventoryScreen screen) {
        return screen.children().stream().filter(w -> w instanceof Button b && b.getWidth()==22 && b.getHeight()==22)
            .map(w -> ((Button)w).getMessage().getString()).toList();
    }
    private static JsonArray received(InventoryScreen screen) {
        try {
            var field=InventoryRecipeBook.class.getDeclaredField("recipes"); field.setAccessible(true);
            return ((JsonArray)field.get(InventoryRecipeBook.get(screen))).deepCopy();
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static String label(Item item) { return item.getDefaultInstance().getHoverName().getString(); }
    private static void search(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
            .map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
    }
    @Override public void runTest(ClientGameTestContext c) {
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc -> { mc.options.languageCode="ko_kr"; mc.getLanguageManager().setSelected("ko_kr"); reload.set(mc.reloadResourcePacks()); });
        c.waitFor(mc -> reload.get().isDone() && mc.gui.overlay()==null);
        try (var world=c.worldBuilder().adjustSettings(ui -> {
            ui.setName("Survival recipe progression order"); ui.setAllowCommands(true); ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p=world.getConnection().getServerPlayer(); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
                dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent(); p.inventoryMenu.broadcastChanges();
            });
            c.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            c.waitFor(mc -> InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
            var catalog=new java.util.concurrent.atomic.AtomicReference<JsonArray>();
            var capacity=new java.util.concurrent.atomic.AtomicInteger();
            c.runOnClient(mc -> {
                var screen=(InventoryScreen)mc.gui.screen(); var first=cards(screen); capacity.set(first.size());
                var expected=List.of(label(ModItems.ROPE),label(ModItems.CHERT_FLAKE),label(ModItems.QUARTZITE_FLAKE),
                    label(ModItems.HORNFELS_FLAKE),label(ModItems.STONE_KNIFE),label(ModItems.STONE_HAMMER),label(ModItems.STONE_AXE));
                check(first.subList(0,Math.min(first.size(),expected.size())).equals(expected.subList(0,Math.min(first.size(),expected.size()))),"Survival first page shows early essentials in progression order: "+first);
                catalog.set(received(screen)); boolean coating=false; int coatings=0;
                for (var value : catalog.get()) {
                    var row=value.getAsJsonObject(); boolean coat=row.get("category").getAsString().equals("coating");
                    if (coat) { coating=true; coatings++; } else check(!coating,"No ordinary recipe can follow any coating");
                }
                check(coatings>0,"Real dynamic coating catalog is present");
                try { java.nio.file.Files.writeString(java.nio.file.Path.of("recipe-book-order-catalog.json"),new GsonBuilder().setPrettyPrinting().create().toJson(catalog.get())); }
                catch (java.io.IOException e) { throw new AssertionError(e); }
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_RECIPE_BOOK_ORDER rows={} coatings={} firstPage={}",catalog.get().size(),coatings,first);
            });
            c.takeScreenshot("survival-first-page-early-essential-recipes");
            int pages=(catalog.get().size()+capacity.get()-1)/capacity.get();
            for (int i=1;i<pages;i++) c.clickScreenButton(">");
            c.runOnClient(mc -> {
                var last=cards((InventoryScreen)mc.gui.screen());
                check(!last.isEmpty() && last.stream().allMatch(name -> name.contains("송진 코팅")),"Last page contains only coating recipes: "+last);
            });
            c.takeScreenshot("survival-last-page-only-coatings");
            c.clickScreenButton(Component.translatable("primitive.category.tools").getString());
            c.runOnClient(mc -> check(cards((InventoryScreen)mc.gui.screen()).subList(0,3).equals(List.of(label(ModItems.STONE_KNIFE),label(ModItems.STONE_HAMMER),label(ModItems.STONE_AXE))),"Tool tab preserves progression"));
            c.takeScreenshot("tools-tab-stone-tools-before-metal-tools");
            c.clickScreenButton(Component.translatable("primitive.category.all").getString());
            search(c,"돌");
            c.runOnClient(mc -> {
                var found=cards((InventoryScreen)mc.gui.screen());
                check(found.size()>=3 && found.subList(0,3).equals(List.of(label(ModItems.STONE_KNIFE),label(ModItems.STONE_HAMMER),label(ModItems.STONE_AXE))),"Search preserves stone tool order");
            });
            search(c,"");
            world.getServer().runOnServer(s -> {
                var p=world.getConnection().getServerPlayer(); p.getInventory().setItem(0,new ItemStack(ModItems.PLANT_FIBER,6)); p.inventoryMenu.broadcastChanges();
            }); c.waitTicks(25);
            c.runOnClient(mc -> {
                var box=mc.gui.screen().children().stream().filter(Checkbox.class::isInstance).map(Checkbox.class::cast).findFirst().orElseThrow();
                var event=new MouseButtonEvent(box.getX()+5,box.getY()+5,new MouseButtonInfo(1,0));
                mc.gui.screen().mouseClicked(event,false); mc.gui.screen().mouseReleased(event);
                check(cards((InventoryScreen)mc.gui.screen()).equals(List.of(label(ModItems.ROPE))),"Craftable-only filter displays the available early recipe");
                check(received((InventoryScreen)mc.gui.screen()).asList().stream().map(v -> v.getAsJsonObject().get("id").getAsString()).toList().equals(catalog.get().asList().stream().map(v -> v.getAsJsonObject().get("id").getAsString()).toList()),"Availability refresh never reorders catalog");
            });
            c.clickScreenButton(label(ModItems.ROPE));
            world.getServer().waitFor(s -> world.getConnection().getServerPlayer().inventoryMenu.getResultSlot().getItem().is(ModItems.ROPE));
            c.waitTicks(5); c.takeScreenshot("craftable-filter-rope-selected-in-survival-grid");
            c.runOnClient(mc -> {
                var screen=(InventoryScreen)mc.gui.screen(); var slot=screen.getMenu().getSlot(0); var bounds=(ContainerScreenAccessor)screen;
                var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));
                screen.mouseClicked(event,false); screen.mouseReleased(event);
            });
            world.getServer().waitFor(s -> world.getConnection().getServerPlayer().inventoryMenu.getCarried().is(ModItems.ROPE));
            world.getServer().runOnServer(s -> {
                var p=world.getConnection().getServerPlayer(); int remaining=p.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(ModItems.PLANT_FIBER)).mapToInt(ItemStack::getCount).sum();
                for(int i=0;i<9;i++)if(p.inventoryMenu.getCraftSlots().getItem(i).is(ModItems.PLANT_FIBER))remaining+=p.inventoryMenu.getCraftSlots().getItem(i).getCount();
                check(remaining==3 && p.inventoryMenu.getCarried().getCount()==1,"Actual native result click consumes exactly three fibers for one rope");
            });
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_RECIPE_BOOK_ORDER_CLIENT_OK survival=true firstPage=true coatingsLast=true category=true search=true craftable=true stableRefresh=true nativeCraft=true");
    }
}
