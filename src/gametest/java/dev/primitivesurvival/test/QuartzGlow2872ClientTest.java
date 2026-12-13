package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.QuartzGeodes;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class QuartzGlow2872ClientTest implements FabricClientGameTest {
    private static final BlockPos AMETHYST = new BlockPos(0, 302, 3);
    private static final BlockPos QUARTZ = AMETHYST.offset(16, 0, 0);

    @Override
    public void runTest(ClientGameTestContext context) {
        boolean iris = FabricLoader.getInstance().isModLoaded("iris");
        try (var world = context.worldBuilder().adjustSettings(ui -> {
            ui.setName("Quartz and amethyst crystal glow");
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setGameMode(GameType.CREATIVE);
                room(player.level(), AMETHYST);
                room(player.level(), QUARTZ);
                player.teleportTo(8.5, 301, 0.5);
            });
            world.getConnection().waitForChunksRender();
            for (var stage : List.of(Blocks.SMALL_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD,
                Blocks.LARGE_AMETHYST_BUD, Blocks.AMETHYST_CLUSTER)) {
                var amethyst = stage.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP);
                var quartz = QuartzGeodes.material(amethyst);
                int adjacentLight = amethyst.getLightEmission() - 1;
                world.getServer().runOnServer(server -> {
                    server.overworld().setBlockAndUpdate(AMETHYST, amethyst);
                    server.overworld().setBlockAndUpdate(QUARTZ, quartz);
                });
                context.waitFor(mc -> mc.level.getBlockState(AMETHYST) == amethyst && mc.level.getBlockState(QUARTZ) == quartz
                    && mc.level.getBrightness(LightLayer.SKY, AMETHYST.north()) == 0
                    && mc.level.getBrightness(LightLayer.SKY, QUARTZ.north()) == 0
                    && mc.level.getBrightness(LightLayer.BLOCK, AMETHYST) == amethyst.getLightEmission()
                    && mc.level.getBrightness(LightLayer.BLOCK, QUARTZ) == amethyst.getLightEmission()
                    && mc.level.getBrightness(LightLayer.BLOCK, AMETHYST.north()) == adjacentLight
                    && mc.level.getBrightness(LightLayer.BLOCK, QUARTZ.north()) == adjacentLight);
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_QUARTZ_GLOW stage={} emission={} adjacent={}", stage,
                    amethyst.getLightEmission(), adjacentLight);
            }
            if (iris) context.runOnClient(mc -> checkIrisMaterials());
            context.getInput().pressKey(options -> options.keyToggleGui);
            for (var position : List.of(AMETHYST, QUARTZ)) {
                double cameraX = position.getX()+1.25;
                world.getServer().runOnServer(server -> world.getConnection().getServerPlayer()
                    .teleportTo(cameraX, 301, .5));
                context.waitFor(mc -> Math.abs(mc.player.getX()-cameraX)<.01);
                Revision2838ClientTest.aim(context, Vec3.atCenterOf(position));
                context.takeScreenshot("2872-"+(position==QUARTZ?"quartz":"amethyst")+"-cluster-glow");
            }
        }
    }

    private static void room(ServerLevel level, BlockPos crystal) {
        for (var position : BlockPos.betweenClosed(crystal.offset(-3, -2, -6), crystal.offset(3, 3, 1))) {
            var delta = position.subtract(crystal);
            boolean wall = Math.abs(delta.getX())==3 || delta.getY()==-2 || delta.getY()==3 || delta.getZ()==-6 || delta.getZ()==1;
            level.setBlock(position, (wall?Blocks.CALCITE:Blocks.AIR).defaultBlockState(), 3);
        }
        level.setBlock(crystal.below(), Blocks.CALCITE.defaultBlockState(), 3);
    }

    @SuppressWarnings("unchecked")
    private static void checkIrisMaterials() {
        try {
            var iris = Class.forName("net.irisshaders.iris.Iris");
            if (Boolean.TRUE.equals(iris.getMethod("isFallback").invoke(null))) {
                throw new AssertionError("Iris must be actively rendering a shader");
            }
            var type = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
            var ids = (Object2IntMap<BlockState>)type.getMethod("getBlockStateIds").invoke(type.getField("INSTANCE").get(null));
            QuartzGeodes.forEachAmethystBlock(block -> {
                for (var amethyst : block.getStateDefinition().getPossibleStates()) {
                    var quartz = QuartzGeodes.material(amethyst);
                    if (!ids.containsKey(amethyst) || ids.getInt(amethyst) != ids.getInt(quartz))
                        throw new AssertionError("Missing equivalent Iris shader material for "+quartz);
                }
            });
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_QUARTZ_IRIS_MATERIALS_OK allStates=true");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
