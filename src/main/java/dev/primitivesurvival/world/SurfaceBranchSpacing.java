package dev.primitivesurvival.world;

import java.util.HashSet;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Horizontal model footprints for fallen branches and nearby surface blocks. */
final class SurfaceBranchSpacing {
    static final VoxelShape SMALL_SHAPE = Block.box(0, 0, 7, 16, 1, 9);
    static final VoxelShape MEDIUM_SHAPE = Block.box(1, 0, 6, 14, 2, 9);
    static final VoxelShape LARGE_SHAPE = Block.box(-8, 0, 6, 24, 3, 10);
    private static final Footprint[] SMALL = rotations(SMALL_SHAPE);
    private static final Footprint[] MEDIUM = rotations(MEDIUM_SHAPE);
    private static final Footprint[] LARGE = rotations(LARGE_SHAPE);
    private static final Footprint[] PEBBLE = rotations(PebbleBlock.PEBBLE_SHAPE);
    private static final Footprint YEW_X = new Footprint(1, 0, 0, 0, .5, 1.5 / 16);
    private static final Footprint YEW_Z = new Footprint(0, 1, 0, 0, .5, 1.5 / 16);
    private static final Footprint CELL = new Footprint(1, 0, 0, 0, .5, .5);
    private static final Map<ServerLevel, ConcurrentLinkedQueue<LevelChunk>> PENDING = new ConcurrentHashMap<>();

    static void initialize() {
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, fresh) ->
            PENDING.computeIfAbsent(world, key -> new ConcurrentLinkedQueue<>()).add(chunk));
        ServerTickEvents.END_LEVEL_TICK.register(world -> {
            var chunks = PENDING.get(world);
            if (chunks == null || chunks.isEmpty()) return;
            var loaded = new HashSet<LevelChunk>();
            var neighbors = new HashSet<LevelChunk>();
            for (LevelChunk chunk; (chunk = chunks.poll()) != null;) {
                var pos = chunk.getPos();
                if (world.getChunkSource().getChunkNow(pos.x(), pos.z()) != chunk) continue;
                loaded.add(chunk);
                // A solid neighbor can load without any branch in its own palette.
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    var neighbor = world.getChunkSource().getChunkNow(pos.x() + dx, pos.z() + dz);
                    if (neighbor != null) neighbors.add(neighbor);
                }
            }
            var candidates = new TreeSet<BlockPos>();
            for (var neighbor : neighbors) neighbor.findBlocks(SurfaceBranchSpacing::isLarge, (pos, state) -> {
                int x = pos.getX() & 15, z = pos.getZ() & 15;
                if (loaded.contains(neighbor) || x == 0 || x == 15 || z == 0 || z == 15) candidates.add(pos.immutable());
            });
            candidates.forEach(pos -> repair(world, pos));
        });
        ServerLevelEvents.UNLOAD.register((server, world) -> PENDING.remove(world));
    }

    static boolean isBranch(BlockState state) {
        return state.is(SurfaceResources.SMALL_BRANCH) || state.is(SurfaceResources.MEDIUM_BRANCH)
            || state.is(SurfaceResources.LARGE_BRANCH) || state.getBlock() instanceof YewBranchBlock;
    }

    private static boolean isLarge(BlockState state) {
        return state.is(SurfaceResources.LARGE_BRANCH);
    }

    @Nullable
    static BlockState clearRotation(LevelReader world, BlockPos pos, BlockState preferred, BlockPos ignored) {
        int first = preferred.getValue(PebbleBlock.ROTATION);
        int directions = isLarge(preferred) || preferred.is(SurfaceResources.SMALL_BRANCH) ? 4 : 8;
        for (int turn = 0; turn < directions; turn++) {
            var state = preferred.setValue(PebbleBlock.ROTATION, (first + turn) % 8);
            if (fits(world, pos, state, ignored)) return state;
        }
        return null;
    }

    static boolean fits(LevelReader world, BlockPos pos, BlockState proposed, BlockPos ignored) {
        var footprint = footprint(proposed);
        boolean large = isLarge(proposed);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            var adjacent = pos.offset(dx, 0, dz);
            if (adjacent.equals(ignored)) continue;
            var other = loadedState(world, adjacent);
            if (other == null || other.isAir()) continue;
            if (isLarge(other) || large && (isBranch(other) || isPebble(other))) {
                if (footprint.overlaps(footprint(other), dx, dz)) return false;
            } else if (large && footprint.overlaps(CELL, dx, dz)) {
                for (var box : other.getShape(world, adjacent).toAabbs()) {
                    if (box.minY >= 3.0 / 16 || box.maxY <= 0) continue;
                    var solid = new Footprint(1, 0, (box.minX + box.maxX) * .5 - .5,
                        (box.minZ + box.maxZ) * .5 - .5, box.getXsize() * .5, box.getZsize() * .5);
                    if (footprint.overlaps(solid, dx, dz)) return false;
                }
            }
        }
        return true;
    }

    private static boolean isPebble(BlockState state) {
        return state.getBlock() instanceof PebbleBlock && !state.is(SurfaceResources.DRY_PLANT);
    }

    @Nullable
    private static BlockState loadedState(LevelReader world, BlockPos pos) {
        if (world instanceof ServerLevel server) {
            var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            return chunk == null ? null : chunk.getBlockState(pos);
        }
        return world.hasChunkAt(pos) ? world.getBlockState(pos) : null;
    }

    private static void repair(ServerLevel world, BlockPos pos) {
        var original = loadedState(world, pos);
        if (original == null || SurfaceCoverBlock.burning(original) || !original.is(SurfaceResources.LARGE_BRANCH)) return;
        var rotated = clearRotation(world, pos, original, pos);
        if (rotated != null) {
            if (rotated != original) world.setBlock(pos, rotated, Block.UPDATE_CLIENTS);
            return;
        }
        // If the old position can't fit, move the same branch to nearby open ground.
        for (var target : BlockPos.withinBoxByManhattanDistance(pos, 2, 0, 2)) {
            var encountered = loadedState(world, target);
            if (encountered == null || !encountered.isAir() || !original.canSurvive(world, target)) continue;
            rotated = clearRotation(world, target, original, pos);
            if (rotated == null || !world.setBlock(target, rotated, Block.UPDATE_CLIENTS)) continue;
            if (!world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS)) {
                world.setBlock(target, encountered, Block.UPDATE_CLIENTS);
            }
            return;
        }
    }

    private static Footprint footprint(BlockState state) {
        if (state.getBlock() instanceof YewBranchBlock) {
            return state.getValue(YewBranchBlock.FACING).getAxis() == Direction.Axis.X ? YEW_X : YEW_Z;
        }
        var rotations = state.is(SurfaceResources.SMALL_BRANCH) ? SMALL : state.is(SurfaceResources.MEDIUM_BRANCH) ? MEDIUM
            : isLarge(state) ? LARGE : PEBBLE;
        return rotations[state.getValue(PebbleBlock.ROTATION)];
    }

    private static Footprint[] rotations(VoxelShape shape) {
        var bounds = shape.bounds();
        double across = (bounds.minZ + bounds.maxZ) * .5 - .5;
        var result = new Footprint[8];
        for (int i = 0; i < result.length; i++) {
            double radians = i * Math.PI / 4;
            double x = Math.cos(radians), z = Math.sin(radians);
            result[i] = new Footprint(x, z, -across * z, across * x,
                bounds.getXsize() * .5, bounds.getZsize() * .5);
        }
        return result;
    }

    private record Footprint(double x, double z, double centerX, double centerZ, double halfLength, double halfWidth) {
        boolean overlaps(Footprint other, int dx, int dz) {
            double separationX = dx + other.centerX - centerX;
            double separationZ = dz + other.centerZ - centerZ;
            return overlapsAlong(other, separationX, separationZ, x, z)
                && overlapsAlong(other, separationX, separationZ, -z, x)
                && overlapsAlong(other, separationX, separationZ, other.x, other.z)
                && overlapsAlong(other, separationX, separationZ, -other.z, other.x);
        }

        private boolean overlapsAlong(Footprint other, double dx, double dz, double axisX, double axisZ) {
            return Math.abs(dx * axisX + dz * axisZ) + 1e-9 < reach(axisX, axisZ) + other.reach(axisX, axisZ);
        }

        private double reach(double axisX, double axisZ) {
            return halfLength * Math.abs(x * axisX + z * axisZ) + halfWidth * Math.abs(-z * axisX + x * axisZ);
        }
    }

    private SurfaceBranchSpacing() {}
}
