package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.MaterialPouchScreen;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.Geology;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PouchMining2863ClientTest implements FabricClientGameTest {
    private static final BlockPos ORE = new BlockPos(0, 222, 0);
    private static final Vec3 STANDING = new Vec3(.5, 221, 3.5);
    private static final int POUCH_SLOT = MaterialPouch.SIZE - 1;
    private static final int INVENTORY_SLOT = 9;

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    private static List<ItemEntity> drops(ServerPlayer p) {
        return p.level().getEntitiesOfClass(ItemEntity.class, new AABB(ORE).inflate(4));
    }

    private static void mineAndCollect(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, Item tool) {
        var ore = Geology.ORES.get("hematite_ore");
        server.accept(p -> {
            p.teleportTo(STANDING.x, STANDING.y, STANDING.z);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
            p.getInventory().setItem(INVENTORY_SLOT, new ItemStack(ModItems.HEMATITE, 4));
            MaterialPouch.get(p).setItem(POUCH_SLOT, new ItemStack(ModItems.HEMATITE, 63));
            p.level().setBlock(ORE, ore.defaultBlockState(), 3);
            p.inventoryMenu.broadcastChanges();
        });
        c.waitFor(mc -> mc.player.position().distanceToSqr(STANDING) < .01
            && mc.player.getMainHandItem().is(tool) && mc.level.getBlockState(ORE).is(ore));
        Revision2838ClientTest.aim(c, Vec3.atCenterOf(ORE));
        c.getInput().holdMouse(1);
        try {
            c.waitFor(mc -> mc.level.getBlockState(ORE).isAir(), 300);
        } finally {
            c.getInput().releaseMouse(1);
        }
        c.waitTicks(12);
        server.accept(p -> {
            var drops = drops(p);
            check(drops.size() == 1 && drops.getFirst().getItem().is(ModItems.HEMATITE)
                && drops.getFirst().getItem().getCount() == 1, "Held mining yields one piece of hematite and no host drop");
            check(p.getMainHandItem().getDamageValue() == 1, "Mining wears the tool once");
            var position = drops.getFirst().position();
            p.teleportTo(position.x, position.y, position.z);
        });
        c.waitFor(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(ORE).inflate(4)).isEmpty());
        server.accept(p -> {
            check(drops(p).isEmpty() && MaterialPouch.get(p).getItem(POUCH_SLOT).getCount() == 64
                && p.getInventory().getItem(INVENTORY_SLOT).getCount() == 4, "Physical pickup favors the pouch over a matching inventory slot");
            PrimitiveSurvival.LOGGER.info("POUCH_MINING2863 tool={} drops=1 wear=1 pouch=64 inventory=4", tool);
        });
    }

    @Override public void runTest(ClientGameTestContext c) {
        TestWorldSave save;
        try (var world = c.worldBuilder().adjustSettings(ui -> {
            ui.setName("Hematite mining and pouch pickup");
            ui.setAllowCommands(true);
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            save = world.getWorldSave();
            Consumer<Consumer<ServerPlayer>> server = task -> world.getServer().runOnServer(s -> task.accept(world.getConnection().getServerPlayer()));
            server.accept(p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                MaterialPouch.get(p).clearContent();
                for (var at : BlockPos.betweenClosed(new BlockPos(-3, 220, -3), new BlockPos(3, 220, 6)))
                    p.level().setBlock(at, Blocks.STONE.defaultBlockState(), 2);
            });
            mineAndCollect(c, server, ModItems.STONE_HAMMER);
            mineAndCollect(c, server, ModItems.IRON_HAMMER);
            mineAndCollect(c, server, Items.IRON_PICKAXE);
        }
        try (var world = save.open()) {
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                check(MaterialPouch.get(p).getItem(POUCH_SLOT).getCount() == 64
                    && p.getInventory().getItem(INVENTORY_SLOT).getCount() == 4, "Both counts survive a disk save and reopen");
                MaterialPouch.open(p);
            });
            c.waitFor(mc -> mc.gui.screen() instanceof MaterialPouchScreen screen
                && screen.getMenu().getSlot(POUCH_SLOT).getItem().getCount() == 64);
            c.clickScreenButton("2");
            c.waitFor(mc -> ((MaterialPouchScreen) mc.gui.screen()).getMenu().page() == 1);
            c.takeScreenshot("2863-hematite-in-pouch-page-two");
        }
        PrimitiveSurvival.LOGGER.info("POUCH_MINING2863_CLIENT_OK actualMines=3 realPickup=true savedCounts=true screenSync=true");
    }
}
