package dev.primitivesurvival.dimensions;

import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.data.worldgen.placement.EndPlacements;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import static net.minecraft.world.entity.EntityTypes.*;

public final class DimensionRules {
    private static final Set<EntityType<?>> NETHER_MOBS=Set.of(PIGLIN,PIGLIN_BRUTE,HOGLIN,GHAST,MAGMA_CUBE,BLAZE,STRIDER,ENDERMAN);
    private static final Set<EntityType<?>> DENIED=Set.of(ZOMBIFIED_PIGLIN,WITHER_SKELETON,ZOGLIN,WITHER,HAPPY_GHAST,SNIFFER,SHULKER,ENDER_DRAGON,END_CRYSTAL);
    private static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<BlockPos> EXIT =
        net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(Identifier.parse("primitive_survival:exit_podium"),
            builder->builder.persistent(BlockPos.CODEC));
    private static final Set<ServerLevel> READY=Collections.newSetFromMap(new WeakHashMap<>());

    private static final Map<ServerLevel,BlockPos> ACTIVE_EXIT=new WeakHashMap<>();
    public static BlockPos exitPosition(ServerLevel level){return ACTIVE_EXIT.get(level);}

    public static void initialize() {
        BiomeModifications.create(Identifier.parse("primitive_survival:dimension_ecology"))
            .add(ModificationPhase.REMOVALS,BiomeSelectors.all(),context->{
                var spawns=context.getMobSpawnSettings();
                for (var type:DENIED) spawns.removeSpawnsOfEntityType(type);
                spawns.removeSpawnsOfEntityType(ENDERMITE);
                context.getGenerationSettings().removeFeature(EndPlacements.END_SPIKE);
                context.getGenerationSettings().removeFeature(EndPlacements.END_GATEWAY_RETURN);
            })
            .add(ModificationPhase.REMOVALS,BiomeSelectors.foundInTheNether(),context->
                context.getMobSpawnSettings().removeSpawnsOfEntityType(SKELETON))
            .add(ModificationPhase.REMOVALS,BiomeSelectors.foundInOverworld()
                .or(BiomeSelectors.foundInTheNether())
                .or(BiomeSelectors.tag(net.minecraft.tags.BiomeTags.IS_NETHER)),
                context->context.getMobSpawnSettings().removeSpawnsOfEntityType(ENDERMAN));
        UseBlockCallback.EVENT.register((p,w,hand,hit)->{
            if (p.isCreative() || p.isSpectator()) return InteractionResult.PASS;
            var stack=p.getItemInHand(hand);
            if (stack.is(Items.RESPAWN_ANCHOR) || stack.is(Items.CRYING_OBSIDIAN) || stack.is(Items.END_CRYSTAL)
                || w.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_LEVEL_TICK.register(level->{
            if (level.dimension()==Level.END && !level.players().isEmpty() && !READY.contains(level)) ensureExit(level);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{READY.clear(); ACTIVE_EXIT.clear();});
    }

    // Keep loaded and summoned Nether endermen out of the forced peaceful despawn path.
    public static boolean allowed(Level level,EntityType<?> type) {
        if (dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level)) return false;
        return level.dimension()==Level.NETHER && NETHER_MOBS.contains(type)
            || level.dimension()==Level.END && (type==ENDERMAN || type==ENDERMITE);
    }
    public static boolean deny(Level level,EntityType<?> type,EntitySpawnReason reason) {
        if (reason==EntitySpawnReason.COMMAND || reason==EntitySpawnReason.SPAWN_ITEM_USE
            || reason==EntitySpawnReason.LOAD || reason==EntitySpawnReason.DIMENSION_TRAVEL) return false;
        if (dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level) && (NETHER_MOBS.contains(type)||type==ENDERMITE)) return true;
        if (DENIED.contains(type) || level.dimension()==Level.NETHER && type==SKELETON) return true;
        return (reason==EntitySpawnReason.NATURAL || reason==EntitySpawnReason.CHUNK_GENERATION)
            && (type==ENDERMITE || type==ENDERMAN && (level.dimension()==Level.OVERWORLD || level.dimension()==Level.NETHER));
    }

    /** New islands receive a podium once. Activate an old empty bedrock ring without rebuilding it. */
    public static void ensureExit(ServerLevel level) {
        if (dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level) || level.dimension()!=Level.END || !READY.add(level)) return;
        // Arrival is at x=100. With short view distances the origin chunk may not yet be loaded.
        var central=level.getChunkAt(BlockPos.ZERO);
        var saved=central.getAttached(EXIT);
        if (saved!=null && level.getBlockState(saved.east()).is(Blocks.END_PORTAL)) {ACTIVE_EXIT.put(level,saved);return;}
        var origin=saved==null?BlockPos.ZERO:saved;
        var top=origin.atY(level.getChunkAt(origin).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,origin.getX(),origin.getZ()));
        for(int y=top.getY();y>=level.getMinY()+1;y--) {
            var center=origin.atY(y);
            if (level.getBlockState(center.east()).is(Blocks.END_PORTAL)) {ACTIVE_EXIT.put(level,center);return;}
            if (level.getBlockState(center).is(Blocks.BEDROCK) && level.getBlockState(center.east(3)).is(Blocks.BEDROCK)
                && level.getBlockState(center.west(3)).is(Blocks.BEDROCK)) {
                ACTIVE_EXIT.put(level,center);
                for(var p:BlockPos.betweenClosed(center.offset(-2,0,-2),center.offset(2,0,2)))
                    if (p.closerThan(center,2.5) && level.isEmptyBlock(p)) level.setBlockAndUpdate(p,Blocks.END_PORTAL.defaultBlockState());
                return;
            }
        }
        for (var offset:BlockPos.withinBoxByManhattanDistance(BlockPos.ZERO,16,0,16)) {
            var site=offset.atY(level.getChunkAt(offset).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,offset.getX(),offset.getZ())).immutable();
            if (!level.getBlockState(site).is(Blocks.END_STONE)) continue;
            boolean clear=true;
            for (var p:BlockPos.betweenClosed(site.offset(-4,-1,-4),site.offset(4,32,4))) {
                var state=level.getBlockState(p);
                if (!state.isAir() && !state.is(Blocks.END_STONE)) {clear=false;break;}
            }
            if (clear) {
                new EndPodiumFeature(true).place(level,level.getChunkSource().getGenerator(),level.getRandom(),site);
                central.setAttached(EXIT,site);
                ACTIVE_EXIT.put(level,site);
                dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("Active End return portal at {}",site);
                return;
            }
        }
        // A developed legacy island may have no bare patch. Keep the player's builds intact.
        int roof=top.getY();
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)
            roof=Math.max(roof,level.getChunk(x>>4,z>>4).getHeight(Heightmap.Types.WORLD_SURFACE,x,z));
        var fallback=new BlockPos(0,roof+2,0);
        if (fallback.getY()+4<=level.getMaxY()) {
            new EndPodiumFeature(true).place(level,level.getChunkSource().getGenerator(),level.getRandom(),fallback);
            central.setAttached(EXIT,fallback);
            ACTIVE_EXIT.put(level,fallback);
        } else dev.primitivesurvival.PrimitiveSurvival.LOGGER.warn("No room for an End podium near {}",top);
    }
}
