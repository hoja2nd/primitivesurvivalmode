package dev.primitivesurvival.dimensions;

import com.mojang.serialization.Codec;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.core.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.levelgen.structure.BuiltinStructures.*;

/** Record actual writes, never the entire bounding box. One packed bit per local coordinate. */
public final class DimensionStructures {
    private static final AttachmentType<BitSet> BUILDING = AttachmentRegistry.create(
        Identifier.parse("primitive_survival:piglin_building"), b->b.persistent(Codec.LONG_STREAM.xmap(stream->BitSet.valueOf(stream.toArray()),
            bits->Arrays.stream(bits.toLongArray()))));
    private static final ThreadLocal<ResourceKey<Structure>> active=new ThreadLocal<>();

    public static void initialize(){DimensionRules.initialize(); PiglinCitadel.register(); EndRuin.register(); CitadelSite.initialize(); FortressLava.initialize();}
    public static boolean allowed(ResourceKey<Structure> key,ResourceKey<Level> dimension) {
        if (!key.identifier().getNamespace().equals("minecraft")) return true;
        if (dimension==Level.OVERWORLD) return key==STRONGHOLD;
        if (dimension==Level.NETHER) return key==FORTRESS || key==BASTION_REMNANT || key==NETHER_FOSSIL;
        return dimension==Level.END && key==END_CITY;
    }
    public static void place(ResourceKey<Structure> key,Runnable placement) {
        var previous=active.get();
        active.set(key);
        try {placement.run();}
        finally {if (previous==null) active.remove(); else active.set(previous);}
    }

    private static int index(ChunkAccess chunk,BlockPos pos) {
        return ((pos.getY()-chunk.getMinY())<<8) | ((pos.getZ()&15)<<4) | (pos.getX()&15);
    }
    public static boolean owned(ChunkAccess chunk,BlockPos pos) {
        BitSet bits=chunk.getAttached(BUILDING);
        return bits!=null && !chunk.isOutsideBuildHeight(pos) && bits.get(index(chunk,pos));
    }
    public static void forget(ChunkAccess chunk,BlockPos pos) {
        if (!owned(chunk,pos)) return;
        var bits=(BitSet)chunk.getAttached(BUILDING).clone();
        bits.clear(index(chunk,pos));
        chunk.setAttached(BUILDING,bits);
    }

    public static boolean inBastion(){return active.get()==BASTION_REMNANT;}

    /** Called only for WorldGenRegion writes. Live player placements bypass this filter. */
    public static BlockState prepare(BlockState state) {
        if (state.getBlock() instanceof BaseTorchBlock) return Blocks.AIR.defaultBlockState();
        var site=active.get();
        if ((site==STRONGHOLD || site==END_CITY) && EraTechnology.restricted(state.getBlock()))
            return Blocks.AIR.defaultBlockState();
        if (site==END_CITY && (state.is(Blocks.DRAGON_HEAD) || state.is(Blocks.DRAGON_WALL_HEAD)
            || state.is(Blocks.BREWING_STAND))) return Blocks.AIR.defaultBlockState();
        if (site==STRONGHOLD) {
            if (state.is(Blocks.SPAWNER) || state.is(Blocks.BOOKSHELF)) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            if (state.is(Blocks.INFESTED_STONE_BRICKS)) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        if (site==NETHER_FOSSIL && state.is(Blocks.DRIED_GHAST)) return Blocks.AIR.defaultBlockState();
        if (site==BASTION_REMNANT) {
            if (state.is(Blocks.CRYING_OBSIDIAN)) return dev.primitivesurvival.world.Geology.ROCKS.get("obsidian").defaultBlockState();
            if (state.is(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)) return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        return state;
    }
    public static void record(WorldGenLevel level,BlockPos pos,BlockState state) {
        var site=active.get();
        if (site!=BASTION_REMNANT && site!=FORTRESS) return;
        if(site==FORTRESS && state.isAir())FortressLava.record(pos);
        var chunk=level.getChunk(pos);
        if (chunk.isOutsideBuildHeight(pos)) return;
        boolean building=!state.isAir() && state.getFluidState().isEmpty() && !state.is(Blocks.NETHER_WART)
            && !state.is(Blocks.NETHERRACK) && !state.is(Blocks.LAVA) && !state.is(Blocks.FIRE);
        var bits=chunk.getAttached(BUILDING);
        if (bits==null && building) {
            bits=new BitSet();
            chunk.setAttached(BUILDING,bits);
        }
        if (bits!=null) bits.set(index(chunk,pos),building);
    }

    public static void garden(ServerLevel level,AbstractPiglin pig) {
        var home=pig.blockPosition();
        if (level.dimension()!=Level.NETHER || !level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        boolean fortress=level.structureManager().getStructureWithPieceAt(home,s->s.is(FORTRESS)).isValid();
        if(!fortress && !CitadelSite.aboveFloor(level.getChunkAt(home),home))return;
        var bag=((PiglinMarket.Partner)pig).stock();
        for (var pos:BlockPos.withinBoxByManhattanDistance(home,4,1,4)) {
            var soil=pos.below();
            if (!level.getBlockState(soil).is(Blocks.SOUL_SAND)) continue;
            var chunk=level.getChunkAt(soil);
            if(!owned(chunk,soil) || !fortress && !CitadelSite.bed(chunk,soil))continue;
            var state=level.getBlockState(pos);
            if (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE)==NetherWartBlock.MAX_AGE) {
                var crop=new ItemStack(Items.NETHER_WART,1+pig.getRandom().nextInt(3));
                if (level.setBlock(pos,Blocks.NETHER_WART.defaultBlockState(),3)) {
                    var extra=bag.addItem(crop);
                    if (!extra.isEmpty()) Block.popResource(level,pos,extra);
                }
                return;
            }
            if (state.isAir() && bag.countItem(Items.NETHER_WART)>0) {
                if (level.setBlock(pos,Blocks.NETHER_WART.defaultBlockState(),3)) bag.removeItemType(Items.NETHER_WART,1);
                return;
            }
        }
    }

    public static void settle(ServerLevelAccessor level,BoundingBox bounds,BlockPos origin,boolean end) {
        for (var at:BlockPos.withinBoxByManhattanDistance(origin,5,6,5)) {
            if (!bounds.isInside(at) || !level.isEmptyBlock(at) || !level.isEmptyBlock(at.above())
                || end && !level.isEmptyBlock(at.above(2))) continue;
            var floor=level.getBlockState(at.below());
            if (end ? !(floor.is(Blocks.PURPUR_BLOCK) || floor.is(Blocks.PURPUR_PILLAR) || floor.is(Blocks.END_STONE_BRICKS)
                || floor.is(Blocks.PURPUR_SLAB)) : !floor.is(Blocks.NETHER_BRICKS)) continue;
            Mob resident=end ? EntityTypes.ENDERMAN.create(level.getLevel(),EntitySpawnReason.STRUCTURE)
                : EntityTypes.PIGLIN.create(level.getLevel(),EntitySpawnReason.STRUCTURE);
            if (resident==null) return;
            resident.setPos(Vec3.atBottomCenterOf(at));
            if(!end)resident.setBaby(false);
            resident.finalizeSpawn(level,level.getCurrentDifficultyAt(at),EntitySpawnReason.STRUCTURE,null);
            if (!end) resident.setHomeTo(at.immutable(),8);
            if (!end && resident.getMainHandItem().isEmpty())
                resident.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(dev.primitivesurvival.combat.MetalWeapons.goldSword()));
            resident.setPersistenceRequired();
            level.addFreshEntity(resident);
            return;
        }
    }
}
