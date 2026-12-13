package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.crafting.RecipeKnowledge;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.fire.BeltLanterns;
import dev.primitivesurvival.fire.Lanterns;
import dev.primitivesurvival.fire.LightingClock;
import dev.primitivesurvival.fire.LightingRules;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class BronzeLantern2895ClientTest implements FabricClientGameTest {
    private static final int BELT_SLOT = 11;

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().adjustSettings(ui -> {
            ui.setName("Bronze lantern refill and water at waist height");
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            world.getConnection().waitForChunksRender();
            c.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setGameMode(GameType.SURVIVAL);
                check(!RecipeKnowledge.hasLesson(player, RecipeLessons.LANTERN), "The player has never read the lantern lesson");
                player.inventoryMenu.getCraftSlots().setItem(8,new ItemStack(Lanterns.ITEM));
                player.inventoryMenu.getCraftSlots().setItem(1,new ItemStack(ModItems.RESIN,2));
                HandCrafting.refresh(player);
                player.inventoryMenu.broadcastChanges();
            });
            c.waitFor(mc -> Lanterns.remaining(mc.player.inventoryMenu.getResultSlot().getItem(), LightingClock.now()) == LightingRules.lanternLifetime());
            c.takeScreenshot("2895-bronze-lantern-manual-refill");
            c.runOnClient(mc -> {
                var screen = (InventoryScreen) mc.gui.screen();
                var result = screen.getMenu().getSlot(0);
                var bounds = (ContainerScreenAccessor) screen;
                var click = new MouseButtonEvent(bounds.primitive$getLeft()+result.x+8,
                    bounds.primitive$getTop()+result.y+8,new MouseButtonInfo(1,0));
                screen.mouseClicked(click,false);
                screen.mouseReleased(click);
            });
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().inventoryMenu.getCarried().is(Lanterns.ITEM));

            var pond = new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var lantern = player.inventoryMenu.getCarried();
                long now = LightingClock.now();
                check(Lanterns.remaining(lantern,now) == LightingRules.lanternLifetime()
                    && player.inventoryMenu.getCraftSlots().getItem(1).getCount() == 1,
                    "The real result click consumes one fuel and refills the existing lantern");
                player.inventoryMenu.setCarried(ItemStack.EMPTY);
                player.getInventory().setItem(BELT_SLOT,Lanterns.ignite(lantern,now));
                player.inventoryMenu.broadcastChanges();
                var origin = player.blockPosition();
                var dry = new BlockPos((origin.getX()&~15)+5,225,(origin.getZ()&~15)+8);
                pond.set(dry.east(4));
                for (var at : BlockPos.betweenClosed(dry.offset(-3,-1,-3),dry.offset(7,-1,3))) {
                    player.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);
                }
                player.teleportTo(dry.getX()+.5,dry.getY(),dry.getZ()+.5);
            });
            c.runOnClient(mc -> {
                mc.player.closeContainer();
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            c.waitFor(mc -> !BeltLanterns.display(mc.player).isEmpty());
            c.takeScreenshot("2895-bronze-lantern-lit-on-belt");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var at = pond.get();
                player.level().setBlock(at,Blocks.WATER.defaultBlockState(),3);
                player.teleportTo(at.getX()+.5,at.getY(),at.getZ()+.5);
            });
            c.waitFor(mc -> {
                var lantern = mc.player.getInventory().getItem(BELT_SLOT);
                return lantern.is(Lanterns.ITEM) && !Lanterns.burning(lantern,LightingClock.now()) && BeltLanterns.display(mc.player).isEmpty();
            });
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var lantern = player.getInventory().getItem(BELT_SLOT);
                check(!player.isUnderWater() && Lanterns.remaining(lantern,LightingClock.now()) > 0,
                    "Waist-level water extinguishes the actual carried item and saves its remaining fuel");
            });
            c.takeScreenshot("2895-bronze-lantern-doused-at-waist");
        }
        PrimitiveSurvival.LOGGER.info("BRONZE_LANTERN2895_CLIENT_OK manualWithoutLesson=true oneFuel=true beltWater=true fuelPreserved=true syncedDisplay=true");
    }
}
