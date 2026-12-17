package dev.primitivesurvival.tribes;

import dev.primitivesurvival.world.Geology;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;

/** Repair registered frames once; never recreate missing blocks or replace unrelated construction. */
public final class CampPortalFrames {
    public static List<BlockPos> frame(CampSites sites,BlockPos anchor){
        var room=sites.places().getOrDefault("laboratory",List.of()).stream().filter(p->p.distSqr(anchor)<=144&&!p.equals(anchor)).min(Comparator.comparingDouble(p->p.distSqr(anchor))).orElse(null);if(room==null)return List.of();
        var inward=Direction.getApproximateNearest(room.getX()-anchor.getX(),0,room.getZ()-anchor.getZ());var right=inward.getCounterClockWise();var result=new ArrayList<BlockPos>();
        for(int x=-1;x<=2;x++)for(int y=0;y<=4;y++)if(x==-1||x==2||y==0||y==4)result.add(anchor.relative(right,x).above(y));return List.copyOf(result);
    }
    public static CampSites repair(ServerLevel w,CampLedger.Camp camp){
        var sites=camp.sites();if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(w)||!camp.culture().equals("pale")||sites.places().containsKey("portal_frames_checked"))return sites;
        var points=new LinkedHashSet<BlockPos>();for(var anchor:sites.places().getOrDefault("laboratory_portal",List.of()))points.addAll(frame(sites,anchor));
        for(var at:points)if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null)return null;
        for(var at:points){var current=w.getBlockState(at);if(current.getBlock()==Geology.ROCKS.get("obsidian"))continue;var natural=Geology.rock(Geology.column(w,w.getChunkSource().getGenerator(),at.getX(),at.getZ()).at(at.getY()));
            if(current.is(natural)&&Geology.host(current))w.setBlock(at,Geology.ROCKS.get("obsidian").defaultBlockState(),3);
        }
        var places=new LinkedHashMap<>(sites.places());places.put("portal_frames_checked",List.of());return new CampSites(sites.version(),sites.radius(),sites.buildings(),places,sites.livestock(),sites.raid());
    }
    private CampPortalFrames(){}
}
