package dev.primitivesurvival.dimensions;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.*;
import net.minecraft.world.phys.AABB;

public final class NetherPopulation {
    private NetherPopulation() {}

    /** Called only after the native spawn roll succeeds. Do not inspect live entities from a generation worker. */
    public static boolean hasRoom(ServerLevelAccessor world,EntityType<?> type,EntitySpawnReason reason,BlockPos pos,RandomSource random) {
        var level=world.getLevel();
        if (level.dimension()!=Level.NETHER) return true;
        boolean natural=reason==EntitySpawnReason.NATURAL || reason==EntitySpawnReason.CHUNK_GENERATION;
        if (natural && (type==EntityTypes.PIGLIN || type==EntityTypes.PIGLIN_BRUTE)
                && CitadelSite.keepRoof(world.getChunk(pos),pos)) return false;
        if (natural && type==EntityTypes.GHAST) {
            if (random.nextInt(4)!=0) return false;
            if (!level.getServer().isSameThread()) return true;
            var area=new AABB(pos).inflate(128,level.getHeight(),128);
            int nearby=0;
            for (var other:level.getEntitiesOfClass(Ghast.class,area)) {
                double dx=other.getX()-pos.getX()-.5, dz=other.getZ()-pos.getZ()-.5;
                if (dx*dx+dz*dz<96*96 || ++nearby>=2) return false;
            }
            return true;
        }
        boolean cage=reason==EntitySpawnReason.SPAWNER && type==EntityTypes.BLAZE;
        if ((!natural && !cage) || !level.getServer().isSameThread()) return true;
        if (!fortressMob(type) || !level.structureManager().getStructureWithPieceAt(pos,
                s->s.is(BuiltinStructures.FORTRESS)).isValid()) return true;
        var nearby=level.getEntitiesOfClass(Mob.class,new AABB(pos).inflate(8,4,8),e->fortressMob(e.getType()));
        if (type!=EntityTypes.BLAZE) return nearby.isEmpty();
        if (!cage && nearby.stream().anyMatch(e->e.blockPosition().distSqr(pos)<25)) return false;
        return nearby.stream().filter(e->e.getType()==EntityTypes.BLAZE).count()<2;
    }

    private static boolean fortressMob(EntityType<?> type) {
        return type==EntityTypes.PIGLIN || type==EntityTypes.BLAZE || type==EntityTypes.MAGMA_CUBE;
    }

    /** Choose posts from the complete plan in a stable order, before clipping to this chunk. */
    public static void residents(StructureStart start,WorldGenLevel level,BoundingBox bounds) {
        var posts=new ArrayList<BlockPos>();
        var pieces=new ArrayList<>(start.getPieces());
        pieces.sort(Comparator.comparingInt(NetherPopulation::priority));
        for (var piece:pieces) {
            if (piece instanceof BridgeEndFiller || piece instanceof MonsterThrone) continue;
            var center=piece.getBoundingBox().getCenter();
            if (posts.stream().anyMatch(post->post.distSqr(center)<20*20)) continue;
            posts.add(center);
            if (bounds.isInside(center)) DimensionStructures.settle(level,bounds,center,false);
        }
    }

    private static int priority(StructurePiece piece) {
        if (piece instanceof CastleStalkRoom) return 0;
        // The first bridge crossing is serialized as a normal crossing on reload.
        if (piece instanceof BridgeCrossing || piece instanceof CastleEntrance) return 1;
        if (piece instanceof CastleSmallCorridorCrossingPiece || piece instanceof RoomCrossing) return 2;
        return 3;
    }

    public static void returnToPost(AbstractPiglin pig) {
        if (!pig.hasHome() || pig.isWithinHome() || pig.getTarget()!=null || pig.isPassenger()) return;
        var brain=pig.getBrain();
        if (!brain.hasMemoryValue(MemoryModuleType.AVOID_TARGET) && !brain.hasMemoryValue(MemoryModuleType.ANGRY_AT))
            brain.setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(pig.getHomePosition(),.65F,2));
    }
}
