package dev.primitivesurvival.tribes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Structure residents can be embedded by a later native forest-rock decoration. */
final class MossyRockEscape {
    private long retry;
    void tick(TribeNpc npc){
        if(!npc.pale()||!(npc.level() instanceof ServerLevel world)||!npc.isAlive()||npc.isPassenger()||npc.noPhysics)return;
        long now=world.getGameTime();if(now<retry)return;
        var body=npc.getBoundingBox().deflate(.001);
        if(!loaded(world,body))return;
        boolean embedded=false;
        for(var p:BlockPos.betweenClosed(BlockPos.containing(body.minX,body.minY,body.minZ),BlockPos.containing(body.maxX,body.maxY,body.maxZ)))if(world.getBlockState(p).is(Blocks.MOSSY_COBBLESTONE)){embedded=true;break;}
        if(!embedded)return;
        retry=now+20;
        var origin=npc.position();var candidates=new ArrayList<Vec3>();
        // Keep exact horizontal placement when the top of the rock is the nearest safe floor.
        for(int dy=-2;dy<=4;dy++)candidates.add(new Vec3(origin.x,Math.floor(origin.y)+dy,origin.z));
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)if(dx*dx+dz*dz<=16)for(int dy=-2;dy<=4;dy++)candidates.add(new Vec3(Math.floor(origin.x)+dx+.5,Math.floor(origin.y)+dy,Math.floor(origin.z)+dz+.5));
        candidates.sort(Comparator.comparingDouble(origin::distanceToSqr));
        var forbidden=((PenNavigation)npc.getNavigation()).pens().stream().filter(p->!p.contains(origin.x,origin.y,origin.z,npc.getBbWidth()/2)).toList();
        for(var at:candidates){
            var box=npc.getBoundingBox().move(at.subtract(origin)).deflate(.001);
            if(!loaded(world,box.inflate(.5))||forbidden.stream().anyMatch(p->p.contains(at.x,at.y,at.z,npc.getBbWidth()/2)))continue;
            var floor=BlockPos.containing(at).below();var support=world.getBlockState(floor);
            if(!support.isFaceSturdy(world,floor,Direction.UP)||hazard(world,floor)||!world.noCollision(npc,box))continue;
            boolean dangerous=false;
            for(var p:BlockPos.betweenClosed(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ)))if(hazard(world,p)){dangerous=true;break;}
            if(dangerous||!world.getEntitiesOfClass(LivingEntity.class,box,e->e!=npc&&e.isAlive()).isEmpty())continue;
            npc.getNavigation().stop();npc.setPos(at);npc.setDeltaMovement(Vec3.ZERO);npc.fallDistance=0;
            return;
        }
    }
    private static boolean hazard(ServerLevel w,BlockPos p){var s=w.getBlockState(p);return !w.getFluidState(p).isEmpty()||s.is(BlockTags.FIRE)||s.is(Blocks.MAGMA_BLOCK)||s.is(Blocks.CACTUS)||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.SWEET_BERRY_BUSH)||s.getBlock() instanceof CampfireBlock&&s.getValue(CampfireBlock.LIT);}
    private static boolean loaded(ServerLevel w,AABB b){for(int x=((int)Math.floor(b.minX))>>4;x<=((int)Math.floor(b.maxX))>>4;x++)for(int z=((int)Math.floor(b.minZ))>>4;z<=((int)Math.floor(b.maxZ))>>4;z++)if(w.getChunkSource().getChunkNow(x,z)==null)return false;return b.minY>=w.getMinY()&&b.maxY<w.getMaxY();}
}
