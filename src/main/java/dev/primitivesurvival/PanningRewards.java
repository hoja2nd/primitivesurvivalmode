package dev.primitivesurvival;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Brief local guidance applies only to newly committed panning rewards; native pickup owns the transfer. */
public final class PanningRewards {
    private record Guide(ServerPlayer player,long until){}
    private static final Map<ServerLevel,Map<ItemEntity,Guide>> ACTIVE=new IdentityHashMap<>();
    public static void initialize(){ServerTickEvents.END_LEVEL_TICK.register(PanningRewards::tick);ServerLifecycleEvents.SERVER_STOPPED.register(s->ACTIVE.clear());ServerLevelEvents.UNLOAD.register((s,w)->ACTIVE.remove(w));}
    public static ItemEntity spawn(ServerPlayer player,ItemStack stack){
        var w=player.level();var look=player.getLookAngle();var direction=new Vec3(look.x,0,look.z);if(direction.lengthSqr()<1e-6)direction=new Vec3(0,0,1);else direction=direction.normalize();
        var at=player.position().add(direction.scale(.55));var cell=BlockPos.containing(at);
        if(!w.getFluidState(cell).is(FluidTags.WATER)){
            var base=player.blockPosition();BlockPos nearest=null;double best=Double.POSITIVE_INFINITY;
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){var candidate=base.offset(dx,dy,dz);if(!w.getFluidState(candidate).is(FluidTags.WATER))continue;double d=candidate.distToCenterSqr(at);if(d<best){best=d;nearest=candidate;}}
            if(nearest!=null){cell=nearest;at=new Vec3(Math.clamp(at.x,cell.getX()+.1,cell.getX()+.9),at.y,Math.clamp(at.z,cell.getZ()+.1,cell.getZ()+.9));}else{at=player.position();cell=base;}
        }
        double surface=cell.getY()+w.getFluidState(cell).getHeight(w,cell);double y=w.getFluidState(cell).is(FluidTags.WATER)?Math.min(player.getY()+.18,surface-.08):player.getY()+.05;
        var delta=player.position().subtract(at);double length=Math.hypot(delta.x,delta.z);double speed=length<1e-5?0:.035/length;
        var item=new ItemEntity(w,at.x,y,at.z,stack,delta.x*speed,.055,delta.z*speed);item.setThrower(player);item.setPickUpDelay(10);
        if(w.addFreshEntity(item))ACTIVE.computeIfAbsent(w,k->new LinkedHashMap<>()).put(item,new Guide(player,w.getGameTime()+24));return item;
    }
    private static void tick(ServerLevel w){
        var active=ACTIVE.get(w);if(active==null)return;long now=w.getGameTime();
        var iterator=active.entrySet().iterator();while(iterator.hasNext()){
            var entry=iterator.next();var item=entry.getKey();var guide=entry.getValue();var player=guide.player();
            if(item.isRemoved()||item.level()!=w||now>=guide.until()||!player.isAlive()||player.level()!=w||w.getPlayerByUUID(player.getUUID())!=player||item.distanceToSqr(player)>9){iterator.remove();continue;}
            var delta=player.position().add(0,.45,0).subtract(item.position());double horizontal=Math.hypot(delta.x,delta.z);double speed=horizontal<.05?0:Math.min(.045,horizontal*.12)/horizontal;
            var old=item.getDeltaMovement();double rise=delta.y>0?Math.min(.065,Math.max(old.y,.055)):Math.min(old.y,.01);item.setDeltaMovement(old.x*.35+delta.x*speed*.65,rise,old.z*.35+delta.z*speed*.65);item.needsSync=true;
        }
        if(active.isEmpty())ACTIVE.remove(w);
    }
}
