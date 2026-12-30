package dev.primitivesurvival.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.appearance.AppearanceProfile;
import dev.primitivesurvival.appearance.PlayerAppearance;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.crafting.RecipeBookPackets;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.Facilities;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import dev.primitivesurvival.network.HandPayloads;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class HearthMenuClientTest implements FabricClientGameTest {
    private static final BlockPos A = new BlockPos(0, 221, 3);
    private static final BlockPos B = A.east();
    private static final String HEAD = "primitive_survival:iron_hammer_head";
    private static final String PLATES = "primitive_survival:iron_plates";

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static FacilityBlockEntity hearth(ServerPlayer player, BlockPos pos) {
        return (FacilityBlockEntity)player.level().getBlockEntity(pos);
    }

    private static int waitForBook(ClientGameTestContext c, int previous) {
        c.waitFor(mc -> mc.gui.screen() instanceof FacilityScreen screen
            && screen.getMenu().containerId != previous && InventoryRecipeBook.get(screen).hasCatalog());
        return c.computeOnClient(mc -> mc.player.containerMenu.containerId);
    }

    private static List<String> cards(ClientGameTestContext c) {
        return c.computeOnClient(mc -> mc.gui.screen().children().stream()
            .filter(widget -> widget instanceof Button button && button.getWidth() == 22 && button.getHeight() == 22)
            .map(widget -> ((Button)widget).getMessage().getString()).toList());
    }

    private static void send(ServerPlayer player, JsonObject message) {
        ServerPlayNetworking.send(player, new HandPayloads.Sync(message.toString()));
    }

    private static void checkB(ServerPlayer player) {
        var b = hearth(player, B);
        check(b.selected.equals(PLATES) && b.batch == 1 && b.getItem(4).is(Items.IRON_INGOT)
            && b.getItem(4).getCount() == 1 && b.getItem(3).isEmpty()
            && player.getInventory().countItem(Items.IRON_INGOT) == 3, "B must keep one ingot and three spare");
        check(hearth(player, A).selected.equals(HEAD) && hearth(player, A).getItem(3).is(Items.IRON_INGOT)
            && hearth(player, A).getItem(4).is(Items.IRON_INGOT), "A must retain its own hammer head layout");
    }

    @Override public void runTest(ClientGameTestContext c) {
        TestWorldSave save;
        try (var world = c.worldBuilder().adjustSettings(ui -> {
            ui.setName("Hearth menus");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            save = world.getWorldSave();
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                PlayerAppearance.accept(p, AppearanceProfile.DEFAULT);
                for (var pos : BlockPos.betweenClosed(-3, 220, -3, 3, 220, 5))
                    p.level().setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                p.teleportTo(.5, 221, .5);
                for (var pos : List.of(A, B))
                    p.level().setBlock(pos, Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(), 3);
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(ModItems.IRON_HAMMER));
                p.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 6));
                p.openMenu(hearth(p, A));
            });
            int a = waitForBook(c, 0);
            var old = c.computeOnClient(mc -> {
                var request = RecipeBookPackets.message(mc.player.containerMenu);
                request.addProperty("facility", true);
                request.addProperty("browse_revision", "");
                InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(HEAD);
                return request;
            });
            world.getServer().waitFor(s -> hearth(world.getConnection().getServerPlayer(), A).batch == 1);
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                p.openMenu(hearth(p, B));
            });
            int b = waitForBook(c, a);
            String card = RecipeCatalog.bookGroup(PLATES);
            c.runOnClient(mc -> InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(card));
            c.waitFor(mc -> mc.player.containerMenu.getSlot(4).getItem().is(Items.IRON_INGOT)
                && InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).selected().equals(card)
                && !InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasGhostPreview());
            var first = cards(c);
            c.clickScreenButton(">");
            var page = cards(c);
            check(!page.isEmpty() && !page.equals(first), "B must show a different page");
            c.runOnClient(mc -> {
                InventoryRecipeBook.request(old);
                old.addProperty("select", HEAD);
                InventoryRecipeBook.request(old);
            });
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                var list = new JsonObject();
                list.addProperty("menu", a);
                list.addProperty("station", "large_hearth");
                list.addProperty("selected", HEAD);
                list.addProperty("status", "");
                list.add("recipes", new JsonArray());
                send(p, list);
                var preview = new JsonObject();
                preview.addProperty("menu", a);
                preview.addProperty("station", "large_hearth");
                preview.addProperty("preview", card);
                preview.addProperty("variant", PLATES);
                preview.addProperty("missing", 16);
                preview.addProperty("option", 0);
                send(p, preview);
                for (var message : List.of(list, preview)) {
                    message.addProperty("menu", b);
                    message.addProperty("station", "small_hearth");
                    send(p, message);
                    message.remove("menu");
                    message.addProperty("station", "large_hearth");
                    send(p, message);
                }
            });
            c.waitTicks(5);
            world.getServer().runOnServer(s -> checkB(world.getConnection().getServerPlayer()));
            check(cards(c).equals(page), "Delayed list replaced B's page");
            c.runOnClient(mc -> {
                var book = InventoryRecipeBook.get((FacilityScreen)mc.gui.screen());
                check(book.selected().equals(card) && !book.hasGhostPreview(), "Delayed selection or preview reached B");
                check(mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                    && mc.player.containerMenu.getSlot(4).getItem().getCount() == 1, "B client grid changed");
                var closed = old.deepCopy();
                closed.addProperty("menu", b);
                mc.player.closeContainer();
                InventoryRecipeBook.request(closed);
            });
            world.getServer().waitFor(s -> {
                var p = world.getConnection().getServerPlayer();
                return p.containerMenu == p.inventoryMenu;
            });
            world.getServer().runOnServer(s -> checkB(world.getConnection().getServerPlayer()));
            System.out.println("HEARTH_MENUS A=" + a + " B=" + b + " stale requests, replies, page and close passed");
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                checkB(p);
                p.openMenu(hearth(p, B));
            });
            waitForBook(c, 0);
            String card = RecipeCatalog.bookGroup(PLATES);
            c.waitFor(mc -> InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).selected().equals(card));
            c.runOnClient(mc -> InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(card));
            c.waitFor(mc -> mc.player.containerMenu.getSlot(4).getItem().getCount() == 2);
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                check(hearth(p, B).batch == 2 && p.getInventory().countItem(Items.IRON_INGOT) == 2,
                    "Fresh request after reconnect must prepare exactly one more batch");
            });
            System.out.println("HEARTH_MENUS disk reopen and fresh selection passed");
        }
    }
}
