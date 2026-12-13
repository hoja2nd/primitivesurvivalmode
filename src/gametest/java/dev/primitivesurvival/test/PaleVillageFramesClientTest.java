package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.records.PaleRecords;
import dev.primitivesurvival.records.RecordShelves;
import dev.primitivesurvival.tribes.CampPiece;
import dev.primitivesurvival.tribes.CampPlan;
import dev.primitivesurvival.tribes.CampStandard;
import dev.primitivesurvival.tribes.TribeNpc;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Compares the same generated pale village with and without its displayed tablets. */
public final class PaleVillageFramesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var normal = new CampPlan(new BlockPos(0, 95, 0), "woodland", 2861, false);
        var pale = new CampPlan(new BlockPos(144, 95, 0), "pale", 2861, false);
        var shelves = pale.sites().places().get("archive_tablet_shelf");
        check(shelves.size() >= 80, "Generated pale village must contain both sets of shelves");
        try (var world = context.worldBuilder().adjustSettings(ui -> {
            ui.setName("Pale village rendering performance");
            ui.setSeed("2861");
            ui.setDifficulty(Difficulty.PEACEFUL);
            ui.setAllowCommands(true);
            ui.setWorldType(new WorldCreationUiState.WorldTypeEntry(ui.getSettings().worldgenLoadContext()
                .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create()) {
            world.getConnection().waitForChunksRender();
            if (FabricLoader.getInstance().isModLoaded("iris")) Palette2858ClientTest.shader(context, Trough2854ClientTest.BLISS);
            context.runOnClient(mc -> {
                mc.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
                mc.options.enableVsync().set(false);
                mc.options.framerateLimit().set(260);
                mc.options.renderDistance().set(12);
                mc.options.simulationDistance().set(5);
                mc.options.fov().set(80);
                mc.getWindow().setWindowed(1920, 1080);
            });
            Consumer<Consumer<ServerPlayer>> onServer = action -> world.getServer().runOnServer(server -> action.accept(world.getConnection().getServerPlayer()));
            onServer.accept(player -> {
                var level = player.level();
                var server = level.getServer();
                level.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
                level.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
                level.getGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(), "time set noon");
                player.setGameMode(GameType.SPECTATOR);
                for (var plan : List.of(normal, pale)) {
                    int x = plan.home.getX(), z = plan.home.getZ();
                    for (var pos : BlockPos.betweenClosed(x - 27, 94, z - 27, x + 27, 94, z + 27)) {
                        level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    }
                    Village2861ClientTest.place(level, new CampPiece(plan));
                }
            });
            view(context, onServer, normal, 8);
            context.waitFor(mc -> mc.level.getBlockState(normal.marker()).is(CampStandard.BLOCK), 1200);
            sample(context, onServer, "woodland-active");
            view(context, onServer, pale, 8);
            expectShelves(context, shelves, true);
            sample(context, onServer, "pale-active-full");
            context.takeScreenshot("pale-village-exterior");
            onServer.accept(player -> player.level().getEntitiesOfClass(TribeNpc.class, new AABB(pale.home).inflate(30))
                .forEach(npc -> npc.setNoAi(true)));
            sample(context, onServer, "pale-frozen-full-a");
            setShelves(onServer, shelves, false);
            expectShelves(context, shelves, false);
            sample(context, onServer, "pale-frozen-empty");
            setShelves(onServer, shelves, true);
            expectShelves(context, shelves, true);
            sample(context, onServer, "pale-frozen-full-b");
            var archive = pale.buildings.stream().filter(b -> b.use().equals("archive")).findFirst().orElseThrow();
            view(context, onServer, Vec3.atBottomCenterOf(pale.buildingAt(archive, 0, 0, 2)), Vec3.atCenterOf(pale.buildingAt(archive, 0, 1, -4)));
            sample(context, onServer, "pale-frozen-inside-full");
            context.takeScreenshot("pale-village-full-archive-interior");
        }
    }

    private static void view(ClientGameTestContext context, Consumer<Consumer<ServerPlayer>> onServer, CampPlan plan, int height) {
        view(context, onServer, Vec3.atBottomCenterOf(plan.flatAt(0, height, 0)), Vec3.atCenterOf(plan.flatAt(0, 0, 13)));
    }

    private static void view(ClientGameTestContext context, Consumer<Consumer<ServerPlayer>> onServer, Vec3 pos, Vec3 target) {
        onServer.accept(player -> player.teleportTo(pos.x, pos.y, pos.z));
        context.waitFor(mc -> mc.player.position().distanceToSqr(pos) < .01);
        Revision2838ClientTest.aim(context, target);
    }

    private static void setShelves(Consumer<Consumer<ServerPlayer>> onServer, List<BlockPos> shelves, boolean filled) {
        onServer.accept(player -> {
            for (var pos : shelves) {
                var level = player.level();
                var shelf = (ChiseledBookShelfBlockEntity) level.getBlockEntity(pos);
                if (filled) {
                    PaleRecords.archive(shelf, pos.asLong());
                    var state = shelf.getBlockState();
                    for (var occupied : ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES) state = state.setValue(occupied, true);
                    level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
                } else {
                    for (int slot = 0; slot < shelf.getContainerSize(); slot++) shelf.removeItem(slot, 1);
                }
            }
        });
    }

    private static void expectShelves(ClientGameTestContext context, List<BlockPos> shelves, boolean full) {
        context.waitFor(mc -> shelves.stream().allMatch(pos -> mc.level.getBlockEntity(pos) instanceof RecordShelves.Display display
            && (display.primitive$tabletDisplay() != 0) == full), 1200);
    }

    private static void sample(ClientGameTestContext context, Consumer<Consumer<ServerPlayer>> onServer, String phase) {
        context.waitTicks(60);
        var fps = new ArrayList<Integer>();
        var frameMs = new ArrayList<Double>();
        var tickMs = new ArrayList<Double>();
        for (int sample = 0; sample < 5; sample++) {
            context.waitTicks(21);
            context.runOnClient(mc -> {
                fps.add(mc.getFps());
                frameMs.add(mc.getFrameTimeNs() / 1e6);
            });
            onServer.accept(player -> tickMs.add(player.level().getServer().getAverageTickTimeNanos() / 1e6));
        }
        PrimitiveSurvival.LOGGER.info("PALE_VILLAGE_FRAMES phase={} fps={} frameMs={} serverTickMs={}", phase, fps, frameMs, tickMs);
    }

    private static void check(boolean valid, String reason) {
        if (!valid) throw new AssertionError(reason);
    }
}
