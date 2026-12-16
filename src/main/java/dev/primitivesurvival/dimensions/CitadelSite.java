package dev.primitivesurvival.dimensions;

import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

/** Protect the airspace above the citadel floor, leaving the lava sea and other structures alone. */
public final class CitadelSite {
    private static final AttachmentType<BlockPos> BASE=AttachmentRegistry.create(
        Identifier.parse("primitive_survival:citadel_floor"),b->b.persistent(BlockPos.CODEC));
    private static final Set<LevelChunk> pending=new LinkedHashSet<>();

    private CitadelSite() {}

    static void mark(ChunkAccess chunk,BlockPos base) {
        chunk.setAttached(BASE,base);
    }

    private static boolean above(BlockPos base,BlockPos at) {
        return base!=null && at.getY()>base.getY()
            && Math.abs(at.getX()-base.getX())<=PiglinCitadel.RADIUS
            && Math.abs(at.getZ()-base.getZ())<=PiglinCitadel.RADIUS;
    }

    static boolean bed(ChunkAccess chunk,BlockPos at) {
        var base=chunk.getAttached(BASE);
        return base!=null && at.getY()==base.getY() && PiglinCitadel.farm(at.getX()-base.getX(),at.getZ()-base.getZ());
    }

    public static boolean aboveFloor(ChunkAccess chunk,BlockPos at) {
        return above(chunk.getAttached(BASE),at);
    }

    public static boolean inside(ChunkAccess chunk,BlockPos at) {
        var base=chunk.getAttached(BASE);
        return above(base,at) && at.getY()<=base.getY()+PiglinCitadel.HEIGHT;
    }

    // Spawn positions are measured at the feet, one block above the terrace or stepped cap.
    static boolean keepRoof(ChunkAccess chunk,BlockPos at) {
        var base=chunk.getAttached(BASE);
        if(base==null)return false;
        int y=at.getY()-base.getY();
        int d=Math.max(Math.abs(at.getX()-base.getX()),Math.abs(at.getZ()-base.getZ()));
        return y>=17 && y<=19 && d<=11 || y>=25 && y<=28 && d<=8;
    }

    public static boolean incoming(ServerLevel level,BlockPos at,Direction direction) {
        if(level.dimension()!=Level.NETHER || at.getY()<=35)return false;
        var chunk=level.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4);
        if(chunk==null)return false;
        var base=chunk.getAttached(BASE);
        if(!above(base,at))return false;
        if(direction==Direction.DOWN)return at.getY()>base.getY()+PiglinCitadel.HEIGHT;
        return !above(base,at.relative(direction.getOpposite()));
    }

    public static void initialize() {
        // Older saves have structure references but no recorded floor. Resolve them after chunk load.
        ServerChunkEvents.CHUNK_LOAD.register((level,chunk,fresh)->{
            if(level.dimension()!=Level.NETHER || chunk.getAttached(BASE)!=null || chunk.getAllReferences().isEmpty())return;
            var bastion=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.BASTION_REMNANT).value();
            if(!chunk.getReferencesForStructure(bastion).isEmpty())pending.add(chunk);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level,chunk)->pending.remove(chunk));
        ServerLifecycleEvents.SERVER_STOPPED.register(server->pending.clear());
        ServerTickEvents.END_LEVEL_TICK.register(level->{
            if(level.dimension()!=Level.NETHER || pending.isEmpty())return;
            for(var chunk:List.copyOf(pending)){
                if(!pending.remove(chunk) || chunk.getLevel()!=level)continue;
                var cp=chunk.getPos();
                var bastion=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.BASTION_REMNANT).value();
                for(var start:level.structureManager().startsForStructure(cp.x(),cp.z(),bastion))
                    for(var piece:start.getPieces()) if(piece instanceof PiglinCitadel citadel) {
                        mark(chunk,citadel.base());
                        drainRunoff(level,chunk,citadel.base());
                    }
            }
        });
    }

    // Run once for pre-existing citadels. Never delete source blocks or player construction.
    static void drainRunoff(ServerLevel level,LevelChunk chunk,BlockPos base) {
        var cp=chunk.getPos();
        int r=PiglinCitadel.RADIUS;
        for(var at:BlockPos.betweenClosed(Math.max(cp.getMinBlockX(),base.getX()-r),base.getY()+1,
                Math.max(cp.getMinBlockZ(),base.getZ()-r),Math.min(cp.getMaxBlockX(),base.getX()+r),
                base.getY()+PiglinCitadel.HEIGHT+1,Math.min(cp.getMaxBlockZ(),base.getZ()+r))) {
            var state=chunk.getBlockState(at);
            if(state.is(Blocks.LAVA) && !state.getFluidState().isSource())
                level.setBlock(at.immutable(),Blocks.AIR.defaultBlockState(),2);
        }
    }
}
