package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.tribes.CampPiece;
import dev.primitivesurvival.tribes.CampPlan;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

public final class PaleTreasuryClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext test) {
        var reload = test.computeOnClient(mc -> {
            mc.options.languageCode = "ko_kr";
            mc.getLanguageManager().setSelected("ko_kr");
            return mc.reloadResourcePacks();
        });
        test.waitFor(mc -> reload.isDone() && mc.gui.overlay() == null);
        reload.join();
        var location = new AtomicReference<BlockPos>();
        try (var world = test.worldBuilder().adjustSettings(ui -> ui.setName("Pale village treasury")).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var level = player.level();
                var plan = new CampPlan(new BlockPos(0, 222, 8), "pale", 2877, false);
                var at = plan.sites().places().get("laboratory_goods").getFirst();
                location.set(at);
                for (var p : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, -1, 4))) {
                    level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
                }
                var bounds = new BoundingBox(at.getX(), at.getY(), at.getZ(), at.getX(), at.getY(), at.getZ());
                var chunk = level.getChunkAt(at).getPos();
                new CampPiece(plan).postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                    RandomSource.create(2877), bounds, chunk, at);
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(at.getX() + .5, at.getY(), at.getZ() + 2.5);
                player.setItemInHand(InteractionHand.MAIN_HAND, RecipeLessons.METEORIC_IRON.tablet());
                player.inventoryMenu.broadcastChanges();
            });
            test.waitFor(mc -> RecipeLessons.onTablet(mc.player.getMainHandItem()) == RecipeLessons.METEORIC_IRON
                && mc.level.getBlockState(location.get()).is(Blocks.CHEST));
            test.runOnClient(mc -> {
                if (!mc.player.getMainHandItem().getHoverName().getString().equals("운철 가공법 점토판")) {
                    throw new AssertionError("The meteoric lesson tablet has its updated Korean item name");
                }
            });
            test.takeScreenshot("2877-meteoric-ironworking-tablet");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.inventoryMenu.broadcastChanges();
            });
            test.waitFor(mc -> mc.player.getMainHandItem().isEmpty());
            Revision2838ClientTest.aim(test, Vec3.atCenterOf(location.get()));
            test.getInput().pressMouse(3);
            test.waitFor(mc -> mc.player.containerMenu instanceof ChestMenu);
            test.runOnClient(mc -> {
                var chest = (ChestMenu) mc.player.containerMenu;
                var items = Records2838GameTests.chestStacks(chest.getContainer());
                var allowed = Records2838GameTests.treasureLimits();
                if (items.size() < 3 || items.size() > 5 || items.stream().anyMatch(item -> !allowed.containsKey(item.getItem()))) {
                    throw new AssertionError("Opening the real generated chest shows only selected valuables: " + items);
                }
            });
            test.takeScreenshot("2877-portal-treasury-no-supplies");
        }
        PrimitiveSurvival.LOGGER.info("PALE_TREASURY_CLIENT_OK koreanName=true nativeChest=true valuablesOnly=true");
    }
}
