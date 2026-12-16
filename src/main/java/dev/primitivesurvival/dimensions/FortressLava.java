package dev.primitivesurvival.dimensions;

import java.util.*;
import dev.primitivesurvival.world.Geology;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleEntrance;

/** Only natural lava exposed by carving a new fortress is eligible for a rock plug. */
public final class FortressLava {
    private static final Direction[] INLETS={Direction.UP,Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST};
    private static final AttachmentType<List<BlockPos>> OPENINGS=AttachmentRegistry.create(
        Identifier.parse("primitive_survival:fortress_openings"),b->b.persistent(BlockPos.CODEC.listOf()));
    private static final Set<LevelChunk> pending=new LinkedHashSet<>();
    private static final ThreadLocal<Set<BlockPos>> carved=new ThreadLocal<>();
    private static final ThreadLocal<Set<BlockPos>> flowTargets=new ThreadLocal<>();
    private FortressLava() {}

    static void record(BlockPos pos) {
        var cells=carved.get();
        if(cells!=null)cells.add(pos.immutable());
    }

    public static void place(StructureStart start,WorldGenLevel level,ChunkPos chunk,Runnable placement) {
        Set<BlockPos> cells=new HashSet<>();
        carved.set(cells);
        try { placement.run(); }
        finally { carved.remove(); }
        // The entrance's integral lava well must still drain down its original shaft.
        for(var piece:start.getPieces())if(piece instanceof CastleEntrance) {
            var box=piece.getBoundingBox();
            var well=box.getCenter().atY(box.minY()+5);
            for(var dir:INLETS)cells.remove(well.relative(dir.getOpposite()));
        }
        cells.removeIf(at->!chunk.equals(ChunkPos.containing(at)) || !level.getBlockState(at).isAir()
            || !exposed(level,at));
        if(cells.isEmpty())return;
        var access=level.getChunk(chunk.x(),chunk.z());
        cells.addAll(access.getAttachedOrElse(OPENINGS,List.of()));
        access.setAttached(OPENINGS,List.copyOf(cells));
    }

    private static boolean exposed(BlockGetter level,BlockPos at) {
        for(var dir:INLETS)if(level.getBlockState(at.relative(dir)).is(Blocks.LAVA))return true;
        return false;
    }

    public static void initialize() {
        ServerChunkEvents.CHUNK_LOAD.register((world,chunk,fresh)->{
            if(world.dimension()==Level.NETHER && chunk.getAttached(OPENINGS)!=null)pending.add(chunk);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((world,chunk)->pending.remove(chunk));
        ServerLifecycleEvents.SERVER_STOPPED.register(server->pending.clear());
        // FlowingFluid needs a live level and a few blocks of slope search beyond each edge.
        // Wait until the neighbours are resident. Never request chunks from a load callback.
        ServerTickEvents.END_LEVEL_TICK.register(world->{
            if(world.dimension()!=Level.NETHER || pending.isEmpty())return;
            for(var chunk:List.copyOf(pending)) {
                var cp=chunk.getPos();
                if(chunk.getLevel()!=world || !world.hasChunksAt(cp.getMinBlockX()-6,cp.getMinBlockZ()-6,
                        cp.getMaxBlockX()+6,cp.getMaxBlockZ()+6))continue;
                pending.remove(chunk);
                finish(world,chunk);
            }
        });
    }

    // A source tick does not update its own level. Capture its native downhill and lateral
    // choices before spreadTo can change the world, including choices away from the passage.
    public static boolean preview(BlockPos destination) {
        var targets=flowTargets.get();
        if(targets==null)return false;
        targets.add(destination.immutable());
        return true;
    }

    public static int finish(ServerLevel world,LevelChunk chunk) {
        var openings=chunk.removeAttached(OPENINGS);
        return openings==null ? 0 : seal(world,openings);
    }

    private static int seal(ServerLevel world,Collection<BlockPos> openings) {
        if(world.dimension()!=Level.NETHER)return 0;
        Set<BlockPos> sources=new TreeSet<>(), passage=new HashSet<>();
        for(var at:openings) {
            if(!world.isEmptyBlock(at))continue;
            passage.add(at.immutable());
            for(var dir:INLETS) {
                var source=at.relative(dir);
                var state=world.getBlockState(source);
                if(state.is(Blocks.LAVA) && state.getFluidState().isSource())sources.add(source);
            }
        }
        int plugs=0;
        for(var source:sources) {
            var state=world.getBlockState(source);
            var targets=new HashSet<BlockPos>();
            flowTargets.set(targets);
            try { state.getFluidState().tick(world,source,state); }
            finally { flowTargets.remove(); }
            if(Collections.disjoint(targets,passage))continue;
            var rock=Blocks.NETHERRACK;
            for(var dir:Direction.values()) {
                var neighbour=world.getBlockState(source.relative(dir));
                if(neighbour.is(Blocks.BASALT) || neighbour.is(Geology.ROCKS.get("basalt")) || neighbour.is(Blocks.BLACKSTONE)) {
                    rock=neighbour.getBlock();
                    break;
                }
            }
            if(world.setBlock(source,rock.defaultBlockState(),2))plugs++;
        }
        return plugs;
    }
}
