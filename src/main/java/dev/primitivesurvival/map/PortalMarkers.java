package dev.primitivesurvival.map;

import dev.primitivesurvival.dimensions.DimensionRules;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.*;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.village.poi.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;

/** Only the owner receives their discovered portals. Portal POIs persist independently of terrain chunks. */
public final class PortalMarkers {
    private static final int LIMIT=512;
    public static final AttachmentType<List<BlockPos>> NETHER=AttachmentRegistry.create(
        Identifier.parse("primitive_survival:nether_map_portals"),builder->builder
            .persistent(BlockPos.CODEC.listOf()).copyOnDeath()
            .syncWith(BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(LIMIT)),AttachmentSyncPredicate.targetOnly()));
    public static final AttachmentType<BlockPos> EXIT=AttachmentRegistry.create(
        Identifier.parse("primitive_survival:end_map_exit"),builder->builder
            .syncWith(BlockPos.STREAM_CODEC,AttachmentSyncPredicate.targetOnly()));

    public static void initialize() {
        ServerTickEvents.END_LEVEL_TICK.register(level->{
            if(level.dimension()==Level.END) {
                var exit=DimensionRules.exitPosition(level);
                if(exit!=null) for(var player:level.players())
                    if(!exit.equals(player.getAttached(EXIT)))player.setAttached(EXIT,exit);
            } else if(level.dimension()==Level.NETHER) {
                for(var player:level.players()) if((player.tickCount+player.getId())%10==0) refresh(player);
            }
        });
    }

    private static boolean portal(ServerLevel level,BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.NETHER_PORTAL);
    }

    private static void refresh(ServerPlayer player) {
        var level=player.level();
        var pois=level.getPoiManager();
        var old=player.getAttachedOrElse(NETHER,List.of());
        var known=new LinkedHashSet<>(old);
        // Consult POI records at chunk edges so a wide frame cannot gain a second pin when partly unloaded.
        known.removeIf(pos->level.hasChunkAt(pos) ? !portal(level,pos) : !pois.existsAtPosition(PoiTypes.NETHER_PORTAL,pos));
        pois.getInSquare(type->type.is(PoiTypes.NETHER_PORTAL),player.blockPosition(),48,PoiManager.Occupancy.ANY)
            .map(PoiRecord::getPos).filter(pos->portal(level,pos) && !portal(level,pos.below())).forEach(pos->{
                var axis=level.getBlockState(pos).getValue(NetherPortalBlock.AXIS);
                var right=Direction.get(Direction.AxisDirection.POSITIVE,axis);
                if(pois.existsAtPosition(PoiTypes.NETHER_PORTAL,pos.relative(right.getOpposite())))return;
                int width=1;
                while(width<21 && pois.existsAtPosition(PoiTypes.NETHER_PORTAL,pos.relative(right,width))) width++;
                if(width>=2 && known.size()<LIMIT) known.add(pos.relative(right,width/2));
            });
        if(!List.copyOf(known).equals(old))player.setAttached(NETHER,List.copyOf(known));
    }

    private PortalMarkers(){}
}
