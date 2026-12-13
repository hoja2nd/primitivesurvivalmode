package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.AnimalBrain;
import dev.primitivesurvival.tribes.CampLedger;
import dev.primitivesurvival.tribes.CampSites;
import dev.primitivesurvival.tribes.CampTerritories;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** Exercises native /summon, a real player, and the server's ordinary AI ticks. */
public final class BearSummonClientTest implements FabricClientGameTest {
    private static final List<String> BEARS = List.of("primitive_survival:bear", "minecraft:polar_bear", "minecraft:panda");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(ui -> {
            ui.setName("Bear summon and player targeting");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.NORMAL);
            ui.setAllowCommands(true);
        }).create()) {
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> onServer = action -> world.getServer().runOnServer(server -> action.accept(world.getConnection().getServerPlayer()));
            onServer.accept(player -> {
                var level = player.level();
                level.getGameRules().set(GameRules.SPAWN_MOBS, false, level.getServer());
                for (var pos : BlockPos.betweenClosed(-35, 300, -16, 35, 300, 35)) {
                    level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                }
                player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                check(CampTerritories.clear(level, new Vec3(.5, 301, .5), 35), "Open-air fixture must be clear of existing camps");
            });
            for (String id : BEARS) verify(context, onServer, id, GameType.SURVIVAL, "normal", false, true);
            for (String id : BEARS) verify(context, onServer, id, GameType.SURVIVAL, "peaceful", false, true);
            for (String id : BEARS) verify(context, onServer, id, GameType.CREATIVE, "normal", false, false);
            onServer.accept(player -> {
                var level = player.level();
                var camp = UUID.randomUUID();
                var ledger = CampLedger.get(level);
                ledger.ensure(camp, level, new BlockPos(0, 301, 0), "woodland");
                ledger.sites(camp, new CampSites(4, 22, 5, Map.of(), Map.of(), CampSites.Raid.EMPTY));
                check(!CampTerritories.clear(level, new Vec3(.5, 301, 7.5), 28), "Camp fixture must protect the bear's position");
            });
            for (String id : BEARS) verify(context, onServer, id, GameType.SURVIVAL, "normal", true, false);
        }
    }

    private static void verify(ClientGameTestContext context, Consumer<Consumer<ServerPlayer>> onServer, String id,
                               GameType mode, String difficulty, boolean camp, boolean attacks) {
        var active = new AtomicReference<PathfinderMob>();
        onServer.accept(player -> {
            player.setGameMode(mode);
            player.teleportTo(.5, 301, .5);
            player.setDeltaMovement(Vec3.ZERO);
            player.setHealth(100);
            player.removeAllEffects();
            var source = player.createCommandSourceStack().withSuppressedOutput();
            var level = player.level();
            var commands = level.getServer().getCommands();
            commands.performPrefixedCommand(source, "difficulty " + difficulty);
            commands.performPrefixedCommand(source, "summon " + id + " 0.5 301 7.5");
            var bears = level.getEntitiesOfClass(PathfinderMob.class, player.getBoundingBox().inflate(10), mob -> AnimalBrain.id(mob).equals(id));
            check(bears.size() == 1, "/summon must create exactly one " + id);
            active.set(bears.getFirst());
        });
        context.waitTicks(105);
        onServer.accept(player -> {
            var bear = active.get();
            var brain = AnimalBrain.get(bear);
            var state = brain == null ? null : brain.state();
            boolean targets = bear.getTarget() == player;
            boolean hit = player.getHealth() < 100;
            double distance = bear.distanceTo(player);
            PrimitiveSurvival.LOGGER.info("BEAR_SUMMON id={} mode={} difficulty={} camp={} state={} targetPlayer={} health={} distance={}",
                id, mode, difficulty, camp, state, targets, player.getHealth(), distance);
            check(targets == attacks && hit == attacks, id + " mode=" + mode + " difficulty=" + difficulty + " camp=" + camp + " expected attack=" + attacks);
            if (camp && !attacks) check(distance > 9, id + " should walk out of the camp instead of pursuing the player");
            bear.discard();
        });
    }

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
