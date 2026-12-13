package dev.primitivesurvival.tribes;

import dev.primitivesurvival.world.LogTroughs;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;

/** One nearby resident walks to an empty shared reserve; partial reserves are left alone. */
public final class CampWaterCare {
    private record Job(UUID worker,UUID camp,BlockPos stand,long until,long ready){}
    private static final Map<ServerLevel,Map<BlockPos,Job>> JOBS=new IdentityHashMap<>();
    private static final Map<ServerLevel,Map<UUID,Long>> RETRY=new IdentityHashMap<>();
    public static void initialize(){ServerLifecycleEvents.SERVER_STOPPED.register(s->{JOBS.clear();RETRY.clear();});}
    public static UUID worker(ServerLevel w,BlockPos at){if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null)return null;var group=LogTroughs.group(w,at);var job=group.isEmpty()?null:JOBS.getOrDefault(w,Map.of()).get(group.getFirst());return job==null?null:job.worker;}
    private static boolean eligible(TribeNpc n){return n.isAlive()&&!n.isRemoved()&&!n.isNoAi()&&!n.isSleeping()&&!n.hired()&&!n.trading()&&n.getTarget()==null&&n.huntVictim==null&&n.raidTarget==null&&!n.retreating&&!n.returningFromCombat&&!n.behavior.equals("lamp");}
    private static List<BlockPos> empty(ServerLevel w,BlockPos at){
        if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null||!(w.getBlockState(at).getBlock() instanceof LogTroughs.Trough))return List.of();
        var group=LogTroughs.group(w,at);if(group.size()!=w.getBlockState(at).getValue(LogTroughs.SPAN))return List.of();
        for(var p:group)if(w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null||w.getBlockState(p).getValue(LogTroughs.LEVEL)!=0)return List.of();return group;
    }
    private static BlockPos stand(ServerLevel w,TribeNpc n,List<BlockPos> group){
        var camp=CampLedger.get(w).get(n.campId());var pen=camp==null?null:PenNavigation.pen(n.campId(),camp);
        var choices=new HashSet<BlockPos>();for(var p:group)for(var d:Direction.Plane.HORIZONTAL)for(int distance=1;distance<=3;distance++)for(int y:new int[]{1,0,2}){var at=p.relative(d,distance).above(y);if((pen==null||!pen.contains(at.getX()+.5,at.getY(),at.getZ()+.5,n.getBbWidth()/2))&&PaleVillageRoutine.standing(w,n,at))choices.add(at);}
        for(var p:choices.stream().sorted(Comparator.comparingDouble(p->p.distToCenterSqr(n.position()))).limit(8).toList()){var path=n.getNavigation().createPath(p,0);if(path!=null&&path.canReach())return p;}return null;
    }
    private static void release(ServerLevel w,BlockPos at,Job job){JOBS.get(w).remove(at);if(w.getEntity(job.worker) instanceof TribeNpc n&&n.behavior.equals("water_refill")&&n.getTarget()==null&&!n.trading()){n.destination=null;n.nextActivity=0;n.getNavigation().stop();}}
    public static boolean work(TribeNpc n,ServerLevel w,CampLedger.Camp camp){
        var jobs=JOBS.computeIfAbsent(w,k->new HashMap<>());var retry=RETRY.computeIfAbsent(w,k->new HashMap<>());long now=w.getGameTime();retry.entrySet().removeIf(e->e.getValue()<=now);
        for(var e:List.copyOf(jobs.entrySet())){var j=e.getValue();var owner=w.getEntity(j.worker);var c=CampLedger.get(w).get(j.camp);var group=empty(w,e.getKey());if(!(owner instanceof TribeNpc resident)||!eligible(resident)||!resident.campId().equals(j.camp)||c==null||c.destroyed()||group.isEmpty()||!group.getFirst().equals(e.getKey())||group.stream().noneMatch(p->c.sites().places().getOrDefault("water_trough",List.of()).contains(p))||now>=j.until){if(now>=j.until)retry.put(j.worker,now+200);release(w,e.getKey(),j);}}
        if(!eligible(n)||camp==null||camp.destroyed())return false;
        BlockPos target=jobs.entrySet().stream().filter(e->e.getValue().worker.equals(n.getUUID())).map(Map.Entry::getKey).findFirst().orElse(null);
        if(target==null){
            if(retry.containsKey(n.getUUID()))return false;
            var targets=camp.sites().places().getOrDefault("water_trough",List.of()).stream().map(p->empty(w,p)).filter(g->!g.isEmpty()).map(List::getFirst).distinct().filter(p->!jobs.containsKey(p)).sorted(Comparator.comparingDouble(p->p.distToCenterSqr(n.position()))).limit(8).toList();
            for(var at:targets){var feet=stand(w,n,empty(w,at));if(feet!=null){target=at;jobs.put(at,new Job(n.getUUID(),n.campId(),feet,now+600,0));n.getNavigation().stop();break;}}
            if(target==null){if(!targets.isEmpty())retry.put(n.getUUID(),now+200);return false;}
        }
        var job=jobs.get(target);n.behavior="water_refill";n.destination=job.stand;
        if(job.stand.distToCenterSqr(n.position().add(0,.5,0))>1||LogTroughs.group(w,target).stream().noneMatch(p->p.distToCenterSqr(n.position())<=20.25))return true;
        n.getNavigation().stop();n.getLookControl().setLookAt(target.getX()+.5,target.getY()+.7,target.getZ()+.5);
        if(job.ready==0){jobs.put(target,new Job(job.worker,job.camp,job.stand,job.until,now+40));return true;}if(now<job.ready)return true;
        LogTroughs.water(w,target,3);w.playSound(null,target,SoundEvents.BUCKET_EMPTY,SoundSource.BLOCKS,1,1);n.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT);release(w,target,job);return true;
    }
    private CampWaterCare(){}
}
