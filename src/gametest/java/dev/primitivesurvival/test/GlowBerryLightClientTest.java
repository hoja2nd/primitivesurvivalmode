package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.DynamicTorchLights;
import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import java.util.Map;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class GlowBerryLightClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext test) {
        var eye = new BlockPos(0, 222, 0);
        var head = new BlockPos(-2, 223, 6);
        var plant = new BlockPos(2, 223, 6);
        TestWorldSave save;
        try (var world = test.worldBuilder().adjustSettings(ui -> ui.setName("Glow berry lighting")).create()) {
            save = world.getWorldSave();
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> server = run -> world.getServer().runOnServer(s -> run.accept(world.getConnection().getServerPlayer()));
            server.accept(p -> {
                var level = p.level();
                for (var at : BlockPos.betweenClosed(-6, 220, -3, 6, 227, 10)) {
                    boolean frame = Math.abs(at.getX()) == 6 || at.getY() == 220 || at.getY() == 227 || at.getZ() == -3 || at.getZ() == 10;
                    level.setBlock(at, (frame ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
                }
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(.5, 221, .5);
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLOW_BERRIES));
                var berriesWithState = new ItemStack(Items.GLOW_BERRIES);
                berriesWithState.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("berries", "true")));
                p.setItemInHand(InteractionHand.OFF_HAND, berriesWithState);
                p.inventoryMenu.broadcastChanges();
            });
            test.waitFor(c -> c.player.getMainHandItem().is(Items.GLOW_BERRIES) && c.player.getOffhandItem().is(Items.GLOW_BERRIES));
            Revision2838ClientTest.aim(test, new Vec3(.5, 222.5, 6.5));
            test.runOnClient(c -> {
                for (var hand : InteractionHand.values()) {
                    check(DynamicTorchLights.emission(c.player.getItemInHand(hand)) == 0, "Held berries emit no native dynamic light");
                }
                check(c.level.getBrightness(LightLayer.BLOCK, eye) == 0, "Neither hand lights the dark room");
                if (FabricLoader.getInstance().isModLoaded("iris")) checkIrisMaterials();
            });
            test.takeScreenshot("2876-dark-room-holding-glow-berries");

            server.accept(p -> {
                var level = p.level();
                for (var hand : InteractionHand.values()) p.setItemInHand(hand, ItemStack.EMPTY);
                level.setBlock(head.above(), Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(plant.above(2), Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(head, ripe(Blocks.CAVE_VINES.defaultBlockState()), 3);
                level.setBlock(plant.above(), Blocks.CAVE_VINES_PLANT.defaultBlockState(), 2);
                level.setBlock(plant, ripe(Blocks.CAVE_VINES_PLANT.defaultBlockState()), 2);
                level.setBlock(plant.below(), Blocks.CAVE_VINES_PLANT.defaultBlockState(), 2);
                level.setBlock(plant.below(2), Blocks.CAVE_VINES.defaultBlockState(), 2);
            });
            test.waitFor(c -> c.level.getBlockState(head).is(Blocks.CAVE_VINES)
                && c.level.getBlockState(plant).is(Blocks.CAVE_VINES_PLANT)
                && c.level.getBrightness(LightLayer.BLOCK, head) == 7 && c.level.getBrightness(LightLayer.BLOCK, plant) == 7
                && c.level.getBrightness(LightLayer.BLOCK, head.north()) == 6 && c.level.getBrightness(LightLayer.BLOCK, plant.north()) == 6
                && c.level.getBrightness(LightLayer.BLOCK, plant.above()) == 6 && c.level.getBrightness(LightLayer.BLOCK, plant.below()) == 6
                && c.level.getBrightness(LightLayer.BLOCK, plant.below(2)) == 5);
            server.accept(p -> p.teleportTo(1.5, 221, 3.5));
            test.waitFor(c -> c.player.getZ() > 3);
            Revision2838ClientTest.aim(test, Vec3.atCenterOf(plant).add(0, -.4, 0));
            test.waitTicks(28);
            test.takeScreenshot("2877-connected-vine-soft-light");

            server.accept(p -> p.level().setBlock(head, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 14), 3));
            world.getServer().waitFor(s -> world.getConnection().getServerPlayer().level().getBrightness(LightLayer.BLOCK, head) == 14);
            server.accept(p -> {
                // Emulate a pre-update save that still stores the old light alongside the same native vine block.
                var chunk = p.level().getChunkAt(head);
                chunk.getSection(chunk.getSectionIndex(head.getY())).setBlockState(head.getX() & 15, head.getY() & 15, head.getZ() & 15,
                    ripe(Blocks.CAVE_VINES.defaultBlockState()));
                chunk.markUnsaved();
            });
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksRender();
            test.waitFor(c -> c.level.getBlockState(head).is(Blocks.CAVE_VINES)
                && c.level.getBrightness(LightLayer.BLOCK, head) == 7 && c.level.getBrightness(LightLayer.BLOCK, head.north()) == 6);
        }
        PrimitiveSurvival.LOGGER.info("GLOW_BERRY_LIGHT_OK bothHands=0 head=7 plant=7 propagatedNeighbor=6 attachedVine=6,5 legacyChunkRelit=true iris={}",
            FabricLoader.getInstance().isModLoaded("iris"));
    }

    private static BlockState ripe(BlockState state) {
        return state.setValue(BlockStateProperties.BERRIES, true);
    }

    private static void check(boolean value, String failure) {
        if (!value) throw new AssertionError(failure);
    }

    private static void checkIrisMaterials() {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            check((boolean) api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)), "An Iris shaderpack is active");
            var settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
            var active = settings.getField("INSTANCE").get(null);
            var itemIds = (Object2IntFunction<?>) settings.getMethod("getItemIds").invoke(active);
            var supplier = Class.forName("net.irisshaders.iris.uniforms.IdMapUniforms$HeldItemSupplier");
            var create = supplier.getDeclaredConstructor(InteractionHand.class, Object2IntFunction.class, boolean.class);
            create.setAccessible(true);
            var update = supplier.getDeclaredMethod("update");
            var id = supplier.getDeclaredMethod("getIntID");
            var brightness = supplier.getDeclaredMethod("getLightValue");
            update.setAccessible(true);
            id.setAccessible(true);
            brightness.setAccessible(true);
            for (var hand : InteractionHand.values()) {
                var uniforms = create.newInstance(hand, itemIds, true);
                update.invoke(uniforms);
                check((int) id.invoke(uniforms) == -1 && (int) brightness.invoke(uniforms) == 0,
                    "Iris gives both berry stacks a non-emissive ID and zero hand light, including block state components");
            }
            // Probe the same preprocess step that receives the already expanded shader sources.
            var processor = Class.forName("net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor");
            var compile = processor.getMethod("glslPreprocessSource", String.class, Iterable.class);
            var bliss = (String) compile.invoke(null, """
                #version 430
                #define BLOCK_CAVE_VINE_BERRIES 178
                #define ITEM_GLOW_BERRIES 1010
                void main() {
                    if (blockId == BLOCK_CAVE_VINE_BERRIES || blockId == ITEM_GLOW_BERRIES) {
                        lightRange = 14.0;
                    }
                    if(mc_Entity.x >= 100 && mc_Entity.x < 300) EMISSIVE = 0.5;
                }
                """, List.of());
            check(bliss.contains("lightRange = 7.0;"), "The Bliss voxel emitter retains a weaker range of seven");
            check(bliss.contains("? 0.025 : 0.5;"), "Only the ripe vine surface loses the strong default self-emission");
            var complementary = (String) compile.invoke(null, """
                #version 430
                if (mat == 20) return vec4(vec3(2.3, 0.9, 0.2) * 3.4, 0.0); // Cave Vines:With Glow Berries
                emission = color.r < 0.75 ? 2.5 : 8.0;
                """, List.of());
            check(complementary.contains("* 1.7") && complementary.contains("? 0.35 : 0.85"),
                "Complementary keeps the berry colors with reduced voxel and surface emission");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not check actual Iris light inputs", e);
        }
    }
}
