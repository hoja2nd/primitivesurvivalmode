package dev.primitivesurvival.tribes;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Loaded camp beds only: one lease per real bed, ordinary paths and native sleeping/standing up. */
public final class NpcNightRest {
    private record Beds(long until,List<BlockPos> heads){}
    private static final Map<ServerLevel,Map<UUID,Beds>> BEDS=new IdentityHashMap<>();
    private static final Map<ServerLevel,Map<BlockPos,UUID>> CLAIMS=new IdentityHashMap<>();
    private final TribeNpc npc;
    private BlockPos bed;
    private long until,retry,nextPath;
    public NpcNightRest(TribeNpc npc){this.npc=npc;}
    public boolean hasBed(){return bed!=null||npc.isSleeping();}
    public static void initialize(){ServerLifecycleEvents.SERVER_STOPPED.register(s->{BEDS.clear();CLAIMS.clear();});}
    private boolean eligible(){return npc.isAlive()&&!npc.isRemoved()&&!npc.isNoAi()&&!npc.hired()&&!npc.trading()&&npc.getTarget()==null&&!npc.isUsingItem()&&npc.raidTarget==null&&!npc.retreating&&!npc.returningFromCombat;}
    private static boolean head(ServerLevel w,BlockPos p){return w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null&&w.getBlockState(p).getBlock() instanceof BedBlock&&w.getBlockState(p).getValue(BedBlock.PART)==BedPart.HEAD;}
    private static boolean outdoors(ServerLevel w,BlockPos p){for(int y=2;y<=6;y++){var above=p.above(y);if(!w.getBlockState(above).getCollisionShape(w,above).isEmpty())return false;}return true;}
    private static List<BlockPos> beds(ServerLevel w,UUID id,CampLedger.Camp camp){
        var cache=BEDS.computeIfAbsent(w,k->new HashMap<>());var known=cache.get(id);long now=w.getGameTime();if(known!=null&&now<known.until)return known.heads;
        var found=new LinkedHashSet<BlockPos>();for(var p:camp.sites().places().getOrDefault("bed",List.of()))if(head(w,p))found.add(p);
        // Older camps have home/rest sites but no bed metadata. Never inspect unloaded chunks.
        var rooms=camp.sites().places().getOrDefault("home",camp.sites().places().getOrDefault("rest",List.of()));
        for(var room:rooms.stream().limit(8).toList())for(var p:BlockPos.betweenClosed(room.offset(-3,-1,-3),room.offset(3,1,3)))if(head(w,p))found.add(p.immutable());
        var result=List.copyOf(found);cache.put(id,new Beds(now+100,result));return result;
    }
    public void wake(){
        if(npc.level() instanceof ServerLevel w){var claims=CLAIMS.get(w);if(claims!=null&&bed!=null)claims.remove(bed,npc.getUUID());}
        if(npc.isSleeping())npc.stopSleeping();
        if(bed!=null||npc.behavior.equals("sleep")){npc.destination=null;npc.nextWork=0;npc.nextActivity=0;}
        bed=null;
    }
    /** Runs even while ordinary camp AI is gated, so saved sleepers wake at dawn or on a threat. */
    public void beforeTick(){
        if(!(npc.level() instanceof ServerLevel w))return;
        if(npc.isSleeping()&&bed==null)bed=npc.getSleepingPos().orElse(null);
        if(npc.isSleeping() && EscapeCampfireGoal.exposed(npc)){wake();retry=w.getGameTime()+100;return;}
        if((bed!=null||npc.isSleeping())&&(!w.isDarkOutside()||!eligible()||bed==null||!head(w,bed))){wake();return;}
        if(npc.isSleeping()){CLAIMS.computeIfAbsent(w,k->new HashMap<>()).put(bed,npc.getUUID());npc.getNavigation().stop();npc.setZza(0);}
    }
    public boolean update(ServerLevel w,CampLedger.Camp camp){
        if(!w.isDarkOutside()||!eligible()){wake();return false;}
        long now=w.getGameTime();var claims=CLAIMS.computeIfAbsent(w,k->new HashMap<>());
        claims.entrySet().removeIf(e->!(w.getEntity(e.getValue()) instanceof TribeNpc owner)||!owner.isAlive()||owner.hired()||!e.getKey().equals(owner.nightRest.bed));
        if(bed!=null&&(!head(w,bed)||!npc.isSleeping()&&now>=until)){wake();retry=now+600;}
        if(bed==null&&now>=retry){
            bed=beds(w,npc.campId(),camp).stream().filter(p->head(w,p)&&!w.getBlockState(p).getValue(BedBlock.OCCUPIED)&&!claims.containsKey(p)).min(Comparator.comparingDouble(p->p.distToCenterSqr(npc.position()))).orElse(null);
            if(bed!=null){claims.put(bed,npc.getUUID());until=now+600;nextPath=0;}else retry=now+100;
        }
        if(bed!=null){npc.behavior="sleep";npc.destination=bed;return true;}
        if(npc.pale()&&npc.villageRoutine.night(w,camp))return true;
        if(!npc.behavior.equals("night_patrol")||npc.destination==null||now>=npc.nextActivity){
            var paths=camp.sites().places().getOrDefault("night_patrol",camp.sites().places().getOrDefault("patrol",List.of()));
            var outside=paths.stream().filter(p->w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null&&outdoors(w,p)&&w.getBlockState(p).getCollisionShape(w,p).isEmpty()&&w.getBlockState(p.above()).getCollisionShape(w,p.above()).isEmpty()&&w.getFluidState(p).isEmpty()).toList();
            if(!outside.isEmpty()){var choices=outside.stream().filter(p->!p.equals(npc.destination)).toList();if(choices.isEmpty())choices=outside;npc.destination=choices.get(npc.getRandom().nextInt(choices.size()));}
            npc.nextActivity=now+160+npc.getRandom().nextInt(120);
        }
        npc.behavior="night_patrol";return true;
    }
    public Goal goal(){return new Goal(){
        {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return bed!=null&&eligible()&&npc.level() instanceof ServerLevel w&&w.isDarkOutside()&&head(w,bed);}
        @Override public void tick(){
            if(npc.isSleeping()){npc.getNavigation().stop();return;}
            double dx=npc.getX()-(bed.getX()+.5),dz=npc.getZ()-(bed.getZ()+.5);
            if(dx*dx+dz*dz<=2.56&&Math.abs(npc.getY()-bed.getY())<1&&npc.level().clip(new net.minecraft.world.level.ClipContext(npc.getEyePosition(),net.minecraft.world.phys.Vec3.atCenterOf(bed).add(0,.5,0),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,npc)).getType()==net.minecraft.world.phys.HitResult.Type.MISS){
                if(!npc.level().getBlockState(bed).getValue(BedBlock.OCCUPIED)){
                    npc.getNavigation().stop();npc.nightLight.suspend();npc.startSleeping(bed);
                }else{wake();retry=npc.level().getGameTime()+100;}
            }else if(npc.level().getGameTime()>=nextPath){nextPath=npc.level().getGameTime()+20;npc.getNavigation().moveTo(bed.getX()+.5,bed.getY(),bed.getZ()+.5,.9);}
        }
        @Override public void stop(){wake();}
    };}
}
