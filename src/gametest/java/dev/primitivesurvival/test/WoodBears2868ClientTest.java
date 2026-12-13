package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.brewing.HerbPlants;
import dev.primitivesurvival.entities.WildAnimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class WoodBears2868ClientTest implements FabricClientGameTest {
    private static final List<String> LOGS = List.of(
        "stripped_pine_log", "willow_log", "stripped_coca_log", "stripped_tea_log", "stripped_yew_log");
    private static final List<String> BEARS = List.of(
        "primitive_survival:bear", "minecraft:polar_bear", "minecraft:panda");
    private static final double[][] SIZES = {
        {1.26, 3.42, 2.07154}, {1.4175, 3.54375, 1.92375}, {1.1875, 2.25, 1.28125}
    };

    @Override
    public void runTest(ClientGameTestContext context) {
        var bears = new ArrayList<UUID>();
        try (var world = context.worldBuilder().adjustSettings(ui -> {
            ui.setName("Stripped wood and adult bear models 0.28.71");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.PEACEFUL);
            ui.setAllowCommands(true);
        }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var level = player.level();
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(1, 301, -6.5);
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(), "time set noon");
                for (var position : BlockPos.betweenClosed(-12, 300, -16, 19, 300, 10)) {
                    level.setBlock(position, Blocks.STONE.defaultBlockState(), 2);
                }
                for (int index = 0; index < LOGS.size(); index++) {
                    var wood = BuiltInRegistries.BLOCK.getValue(Identifier.parse("primitive_survival:" + LOGS.get(index)));
                    var state = wood.defaultBlockState();
                    if (state.isAir()) throw new AssertionError("Missing log: " + LOGS.get(index));
                    if (wood == HerbPlants.WILLOW_LOG) state = state.setValue(HerbPlants.BARK, false);
                    for (var position : BlockPos.betweenClosed(index * 3 - 6, 301, 3, index * 3 - 5, 303, 3)) {
                        level.setBlock(position, state, 3);
                    }
                }
                for (int index = 0; index < BEARS.size(); index++) {
                    var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(BEARS.get(index)));
                    var bear = (AgeableMob) type.create(level, EntitySpawnReason.COMMAND);
                    if (bear == null) throw new AssertionError("Missing bear: " + BEARS.get(index));
                    bear.setAge(0);
                    bear.setNoAi(true);
                    bear.setPos(8.5, 301, -9.5 + index * 3.5);
                    bear.setYRot(0);
                    bear.setYBodyRot(0);
                    bear.setYHeadRot(0);
                    level.addFreshEntity(bear);
                    bears.add(bear.getUUID());
                }
            });
            context.waitFor(mc -> mc.player.getZ() < -6 && bears.stream().allMatch(id -> mc.level.getEntity(id) != null));
            context.getInput().pressKey(options -> options.keyToggleGui);
            Revision2838ClientTest.aim(context, new Vec3(1, 302.4, 3.5));
            context.waitTicks(5);
            context.takeScreenshot("2868-stripped-logs-five-species");
            context.runOnClient(mc -> {
                for (int index = 0; index < BEARS.size(); index++) {
                    var bear = mc.level.getEntity(bears.get(index));
                    var collector = new ModelBounds();
                    submit(mc.getEntityRenderDispatcher().getRenderer(bear), bear, collector);
                    var expected = SIZES[index];
                    if (Math.abs(collector.width()-expected[0])>.0001 || Math.abs(collector.depth()-expected[1])>.0001
                        || Math.abs(collector.height()-expected[2])>.0001) {
                        throw new AssertionError(BEARS.get(index)+" render dimensions "+collector.size());
                    }
                    PrimitiveSurvival.LOGGER.info("PRIMITIVE_BEAR_RENDER_BOUNDS {} {}", BEARS.get(index), collector.size());
                }
            });
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(16, 301, -6));
            context.waitFor(mc -> mc.player.getX() > 14);
            Revision2838ClientTest.aim(context, new Vec3(8.5, 302, -6));
            context.takeScreenshot("2871-adult-bear-models");
            world.getServer().runOnServer(server -> {
                ((WildAnimal)server.overworld().getEntity(bears.get(0))).behavior("warn");
                ((PolarBear)server.overworld().getEntity(bears.get(1))).setStanding(true);
            });
            context.waitFor(mc -> ((WildAnimal)mc.level.getEntity(bears.get(0))).warning()
                && ((PolarBear)mc.level.getEntity(bears.get(1))).getStandingAnimationScale(1)>.99F);
            context.runOnClient(mc -> {
                for (int index=0; index<2; index++) {
                    var bear=mc.level.getEntity(bears.get(index));
                    var shaped=new ModelBounds();
                    submit(mc.getEntityRenderDispatcher().getRenderer(bear),bear,shaped);
                    if (Math.abs(shaped.height()-SIZES[index][2])<.05 && Math.abs(shaped.depth()-SIZES[index][1])<.05)
                        throw new AssertionError("Expected an animated change of pose: "+BEARS.get(index));
                    PrimitiveSurvival.LOGGER.info("PRIMITIVE_BEAR_ANIMATED_BOUNDS {} {}",BEARS.get(index),shaped.size());
                }
            });
            context.takeScreenshot("2871-scaled-warning-and-standing");
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity, S extends EntityRenderState> void submit(
        EntityRenderer<T, S> renderer, Entity bear, ModelBounds collector) {
        S state = renderer.createRenderState((T) bear, 1);
        if (!(state instanceof LivingEntityRenderState living) || living.isBaby || Math.abs(living.bodyRot) > 0.001f
            || Math.abs(living.xRot) > 0.001f || Math.abs(living.yRot) > 0.001f) {
            throw new AssertionError("Expected an adult bear in a neutral pose");
        }
        renderer.submit(state, new PoseStack(), collector, new CameraRenderState());
    }

    private static final class ModelBounds extends SubmitNodeStorage implements VertexConsumer {
        private float minX = Float.POSITIVE_INFINITY, minY = minX, minZ = minX;
        private float maxX = Float.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type,
                                    int light, int overlay, int tint, UvMapping mapping, int outline) {
            if (Float.isFinite(minX)) return;
            model.setupAnim(state);
            model.renderToBuffer(pose, this, light, overlay, tint);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
            return this;
        }

        private String size() {
            if (!(maxX > minX && maxZ > minZ && maxY > minY)) throw new AssertionError("No rendered bear geometry");
            return String.format(Locale.ROOT, "W=%.6f D=%.6f H=%.6f", width(), depth(), height());
        }
        private float width() { return maxX-minX; }
        private float depth() { return maxZ-minZ; }
        private float height() { return maxY-minY; }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setColor(int color) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setUv3(float u, float v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }
}
