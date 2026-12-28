package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.appearance.AppearanceProfile;
import dev.primitivesurvival.appearance.PlayerAppearance;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.Facilities;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import static dev.primitivesurvival.metallurgy.FacilityBlockEntity.*;

public final class IronArmor332ClientTest implements FabricClientGameTest {
    private static final BlockPos POS = new BlockPos(0, 221, 3);

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void click(ClientGameTestContext c, int slot, ContainerInput action) {
        c.runOnClient(mc -> mc.gameMode.handleContainerInput(
            mc.player.containerMenu.containerId, slot, 0, action, mc.player));
        c.waitTicks(4);
    }

    private static void checkGrid(ItemStack stack, char cell, Item plate, int slot) {
        check(cell == '.' ? stack.isEmpty() : stack.getCount() == 1 && stack.is(cell == 'P' ? plate : Items.LEAD),
            "Slot " + slot + " expected " + cell + " but found " + stack);
    }

    @Override public void runTest(ClientGameTestContext c) {
        Item plate = RecipeCatalog.item("primitive_survival:iron_plate");
        try (var world = c.worldBuilder().adjustSettings(ui -> {
            ui.setName("Iron Armor 332");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                PlayerAppearance.accept(p, AppearanceProfile.DEFAULT);
                for (var pos : BlockPos.betweenClosed(-3, 220, -3, 3, 220, 5))
                    p.level().setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                p.teleportTo(.5, 221, .5);
                p.level().setBlock(POS, Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(), 3);
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(ModItems.IRON_HAMMER));
                p.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 9));
                p.getInventory().setItem(10, new ItemStack(Items.LEAD, 2));
                var be = (FacilityBlockEntity)p.level().getBlockEntity(POS);
                be.setItem(EMBER, new ItemStack(ModItems.EMBER));
                be.setItem(FUEL, new ItemStack(Items.CHARCOAL, 4));
                be.setItem(BELLOWS, new ItemStack(ModItems.BELLOWS));
                p.openMenu(be);
            });
            c.waitFor(mc -> mc.gui.screen() instanceof FacilityScreen screen
                && InventoryRecipeBook.get(screen).hasCatalog()
                && mc.player.containerMenu.getSlot(22).getItem().is(Items.IRON_INGOT));
            click(c, 22, ContainerInput.PICKUP);
            click(c, 4, ContainerInput.PICKUP);
            c.waitFor(mc -> mc.player.containerMenu.getSlot(OUTPUT).getItem().getCount() == 18, 1200);
            click(c, OUTPUT, ContainerInput.QUICK_MOVE);
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                check(p.getInventory().countItem(plate) == 18 && p.getInventory().countItem(Items.IRON_INGOT) == 0,
                    "Nine ingots must yield eighteen plates");
                check(p.getInventory().getItem(0).getDamageValue() == 9, "Nine forging operations");
                System.out.println("ARMOR332 ingots=9 plates=18");
            });

            String[] parts = {"helmet", "chestplate", "greaves"};
            String[] grids = {"PPPP.P...", "P.PPPPPPP", "PLPPLP..."};
            int[] remaining = {13, 5, 1};
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                String grid = grids[i];
                Item result = RecipeCatalog.item((i == 2 ? "primitive_survival:" : "minecraft:") + "iron_" + part);
                int plates = remaining[i];
                int leads = i == 2 ? 0 : 2;
                int wear = 10 + i;
                String label = c.computeOnClient(mc -> Component.translatable("primitive.recipe." + part).getString());
                c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                    .map(EditBox.class::cast).findFirst().orElseThrow().setValue(label));
                c.clickScreenButton(label);
                c.waitFor(mc -> mc.player.containerMenu.getSlot(0).getItem().is(plate));
                c.waitTicks(3);
                c.runOnClient(mc -> {
                    var book = InventoryRecipeBook.get((FacilityScreen)mc.gui.screen());
                    check(!book.hasGhostPreview(), "No missing materials for " + part);
                    for (int slot = 0; slot < 9; slot++)
                        checkGrid(mc.player.containerMenu.getSlot(slot).getItem(), grid.charAt(slot), plate, slot);
                });
                world.getServer().runOnServer(s -> {
                    var p = world.getConnection().getServerPlayer();
                    var be = (FacilityBlockEntity)p.level().getBlockEntity(POS);
                    check(be.selected.equals("primitive_survival:iron_" + part), "Iron variant for " + part);
                    for (int slot = 0; slot < 9; slot++)
                        checkGrid(be.getItem(slot), grid.charAt(slot), plate, slot);
                });
                c.takeScreenshot("332-" + part);
                c.waitFor(mc -> mc.player.containerMenu.getSlot(OUTPUT).getItem().is(result), 300);
                click(c, OUTPUT, ContainerInput.QUICK_MOVE);
                world.getServer().runOnServer(s -> {
                    var p = world.getConnection().getServerPlayer();
                    var be = (FacilityBlockEntity)p.level().getBlockEntity(POS);
                    var inventory = p.getInventory();
                    check(inventory.countItem(result) == 1 && be.getItem(OUTPUT).isEmpty(), "One " + part);
                    check(inventory.countItem(plate) == plates && inventory.countItem(Items.LEAD) == leads, "Consumption for " + part);
                    check(inventory.getItem(0).getDamageValue() == wear, "One hammer use for " + part);
                    for (int slot = 0; slot < 9; slot++) check(be.getItem(slot).isEmpty(), "Cleared grid");
                    System.out.println("ARMOR332 " + part + " grid=" + grid + " platesLeft=" + plates + " leadsLeft=" + leads);
                });
            }
        }
    }
}
