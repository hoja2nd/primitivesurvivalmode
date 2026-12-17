package dev.primitivesurvival.client;

import dev.primitivesurvival.records.RecordShelves;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draw stationary tablets as part of the shelf's chunk mesh. */
public final class RecordShelfModel extends WrapperBlockStateModel {
    private static final String[] TABLETS = {"clay_tablet", "clay_tablet_written", "clay_tablet_fired", "clay_tablet_fired_written"};
    private static final int SLOTS = 6;
    private static final ModelState ITEM_GEOMETRY = new ModelState() {};
    private final Mesh[][][] tablets;

    private RecordShelfModel(BlockStateModel shelf, Mesh[][][] tablets) {
        super(shelf);
        this.tablets = tablets;
    }

    public static void initialize() {
        ModelLoadingPlugin.register(context -> {
            // The callback already runs inside the model baker's cache. Keep our mesh local
            // to this reload to avoid a nested computeIfAbsent on the same hash bucket.
            var geometry = new ReloadGeometry();
            context.modifyBlockModelAfterBake().register((model, bake) ->
                bake.state().getBlock() instanceof RecordShelves.Shelf
                    ? new RecordShelfModel(model, geometry.get(bake.baker())) : model);
        });
    }

    private static final class ReloadGeometry {
        private Mesh[][][] value;
        synchronized Mesh[][][] get(ModelBaker baker) {
            if (value == null) value = bakeTablets(baker);
            return value;
        }
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random,
                          Predicate<Direction> isOccluded) {
        super.emitQuads(emitter, world, pos, state, random, isOccluded);
        var facing = state.getValue(ChiseledBookShelfBlock.FACING);
        if (isOccluded.test(facing) || !(world.getBlockEntity(pos) instanceof RecordShelves.Display display)) return;

        int bits = display.primitive$tabletDisplay();
        var slots = tablets[facing.get2DDataValue()];
        for (int slot = 0; slot < SLOTS && bits != 0; slot++, bits >>>= 3) {
            int value = bits & 7;
            if (value > 0 && value <= TABLETS.length) slots[slot][value - 1].outputTo(emitter);
        }
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter world, BlockPos pos, BlockState state, RandomSource random) {
        // Two shelves with identical occupied slots can show different tablets.
        return null;
    }

    private static Mesh[][][] bakeTablets(ModelBaker baker) {
        var meshes = new Mesh[4][SLOTS][TABLETS.length];
        var generator = new ItemModelGenerator().geometry();
        for (int value = 0; value < TABLETS.length; value++) {
            var texture = Identifier.parse("primitive_survival:block/record_shelf/" + TABLETS[value]);
            ModelDebugName name = texture::toString;
            var layer = new TextureSlots.Data.Builder().addTexture("layer0", new Material(texture)).build();
            var quads = generator.bake(new TextureSlots.Resolver().addLast(layer).resolve(name), baker, ITEM_GEOMETRY, name).getQuads(null);

            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var rotation = new Quaternionf().rotationY((float) Math.PI * (2 - facing.get2DDataValue()) / 2);
                for (int slot = 0; slot < SLOTS; slot++) {
                    var mesh = Renderer.get().mutableMesh();
                    var emitter = mesh.emitter();
                    float centerX = (5 - (slot % 3) * 5) / 16f;
                    float centerY = (slot < 3 ? 11.5f : 4.5f) / 16f;
                    for (var quad : quads) {
                        var normal = new Vector3f(-quad.direction().getStepX(), quad.direction().getStepY(), -quad.direction().getStepZ());
                        rotation.transform(normal);
                        emitter.fromBakedQuad(quad).tintIndex(-1).ambientOcclusion(TriState.FALSE)
                            .nominalFace(Direction.getApproximateNearest(normal.x, normal.y, normal.z));
                        for (int vertex = 0; vertex < 4; vertex++) {
                            var point = quad.position(vertex);
                            var position = new Vector3f(centerX - (point.x() - .5f) * .31f,
                                centerY + (point.y() - .5f) * .39f, -.505f - (point.z() - .5f) * .25f);
                            rotation.transform(position);
                            emitter.pos(vertex, position.x + .5f, position.y, position.z + .5f);
                        }
                        emitter.emit();
                    }
                    meshes[facing.get2DDataValue()][slot][value] = mesh.immutableCopy();
                }
            }
        }
        return meshes;
    }
}
