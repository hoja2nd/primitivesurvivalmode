package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.storage.MaterialPouch;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class Hematite2864ClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c) {
        try (var world=c.worldBuilder().adjustSettings(ui -> ui.setName("Hematite hand crafting")).create()) {
            world.getServer().runOnServer(s -> {
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                p.getInventory().setItem(0,new ItemStack(ModItems.THICK_BRANCH));
                MaterialPouch.get(p).setItem(53,new ItemStack(ModItems.HEMATITE,2));
                p.inventoryMenu.broadcastChanges();
            });
            c.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            c.waitFor(mc -> mc.gui.screen() instanceof InventoryScreen screen && InventoryRecipeBook.get(screen).hasCatalog());
            String label=c.computeOnClient(mc -> new ItemStack(ModItems.HEMATITE_POWDER).getHoverName().getString());
            c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue(label));
            c.clickScreenButton(label);
            world.getServer().waitFor(s -> HandCrafting.selected(world.getConnection().getServerPlayer()).equals("primitive_survival:grind_hematite"));
            world.getServer().runOnServer(s -> {
                var p=world.getConnection().getServerPlayer();
                if (!p.inventoryMenu.getCraftSlots().isEmpty() || !p.inventoryMenu.getResultSlot().getItem().isEmpty())
                    throw new AssertionError("The recipe book requires an actual hammer");
                p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.IRON_HAMMER));
                p.inventoryMenu.broadcastChanges();
            });
            c.clickScreenButton(label);
            c.waitFor(mc -> mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.HEMATITE_POWDER));
            c.takeScreenshot("2864-hematite-powder-book-preview");
            c.runOnClient(mc -> {
                var screen=(InventoryScreen)mc.gui.screen();
                var bounds=(ContainerScreenAccessor)screen;
                var slot=screen.getMenu().getResultSlot();
                var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));
                screen.mouseClicked(event,false);
                screen.mouseReleased(event);
            });
            world.getServer().waitFor(s -> world.getConnection().getServerPlayer().getInventory().countItem(ModItems.HEMATITE_POWDER)==1);
            world.getServer().runOnServer(s -> {
                var p=world.getConnection().getServerPlayer();
                if (MaterialPouch.get(p).getItem(53).getCount()!=1 || p.getOffhandItem().getDamageValue()!=1
                    || !p.getInventory().getItem(0).is(ModItems.THICK_BRANCH) || !p.inventoryMenu.getCraftSlots().isEmpty())
                    throw new AssertionError("Actual crafting consumes one pouch ore and one offhand hammer use");
            });
        }
        PrimitiveSurvival.LOGGER.info("HEMATITE2864_CLIENT_OK recipeBook=true pouchOre=1 offhandHammerWear=1 powder=1");
    }
}
