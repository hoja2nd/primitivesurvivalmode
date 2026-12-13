package dev.primitivesurvival.tribes;
import dev.primitivesurvival.fire.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
/** One loaded worker per installed camp lamp; tribal relighting never requires or consumes resin. */
public final class CampLampCare {
    private record Job(UUID worker,UUID camp,long until){}
    private static final Map<ServerLevel,Map<BlockPos,Job>> JOBS=new IdentityHashMap<>();
    private static final Map<ServerLevel,Map<UUID,Long>> RETRY=new IdentityHashMap<>();
    public static void initialize(){ServerLifecycleEvents.SERVER_STOPPED.register(s->{JOBS.clear();RETRY.clear();});}
    public static UUID worker(ServerLevel world,BlockPos at){var job=JOBS.getOrDefault(world,Map.of()).get(at);return job==null?null:job.worker;}
    private static boolean eligible(TribeNpc n){return !n.isSleeping()&&n.isAlive()&&!n.isRemoved()&&!n.isNoAi()&&!n.barbarian()&&!n.hired()&&!n.trading()&&n.getTarget()==null&&n.huntVictim==null&&n.raidTarget==null&&!n.retreating&&!n.returningFromCombat;}
    private static Lanterns.LanternEntity cold(ServerLevel w,BlockPos at){
        if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null||!(w.getBlockEntity(at) instanceof Lanterns.LanternEntity lamp))return null;
        if(lamp.getBlockState().getValue(BlockStateProperties.WATERLOGGED)||Lanterns.burning(lamp.stack(),LightingClock.now()))return null;return lamp;
    }
    private static void release(ServerLevel w,BlockPos at,Job job){
        JOBS.get(w).remove(at);if(w.getEntity(job.worker) instanceof TribeNpc n&&n.behavior.equals("lamp")&&n.getTarget()==null&&!n.trading()){n.destination=null;n.nextActivity=0;n.getNavigation().stop();}
    }
    public static boolean work(TribeNpc n,ServerLevel w,CampLedger.Camp camp){
        var jobs=JOBS.computeIfAbsent(w,k->new HashMap<>());long now=w.getGameTime();var retry=RETRY.computeIfAbsent(w,k->new HashMap<>());retry.entrySet().removeIf(e->e.getValue()<=now);
        for(var e:List.copyOf(jobs.entrySet())){var job=e.getValue();var owner=w.getEntity(job.worker);var c=CampLedger.get(w).get(job.camp);if(!(owner instanceof TribeNpc worker)||!eligible(worker)||!worker.campId().equals(job.camp)||c==null||c.destroyed()||!c.sites().places().getOrDefault("lamp",List.of()).contains(e.getKey())||cold(w,e.getKey())==null||now>=job.until){if(now>=job.until)retry.put(job.worker,now+200);release(w,e.getKey(),job);}}
        if(!eligible(n)||camp==null||camp.destroyed())return false;
        BlockPos target=jobs.entrySet().stream().filter(e->e.getValue().worker.equals(n.getUUID())).map(Map.Entry::getKey).findFirst().orElse(null);
        if(target==null){if(retry.containsKey(n.getUUID()))return false;target=camp.sites().places().getOrDefault("lamp",List.of()).stream().filter(p->!jobs.containsKey(p)&&cold(w,p)!=null).min(Comparator.comparingDouble(p->p.distToCenterSqr(n.position()))).orElse(null);if(target==null)return false;jobs.put(target,new Job(n.getUUID(),n.campId(),now+600));}
        var job=jobs.get(target);var lamp=cold(w,target);if(lamp==null){release(w,target,job);return false;}
        n.behavior="lamp";n.destination=target;if(target.distToCenterSqr(n.position())>9)return true;
        var stack=lamp.stack();if(Lanterns.remaining(stack,LightingClock.now())==0)stack=Lanterns.refill(stack,LightingClock.now());
        lamp.set(Lanterns.ignite(stack,LightingClock.now()));w.playSound(null,target,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,1,1);n.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT);release(w,target,job);return true;
    }
}
