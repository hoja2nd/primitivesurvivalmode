package dev.primitivesurvival.tribes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;

/** Loaded, bounded camp walks and two local duties. Never requires a path block or edits the village. */
public final class PaleVillageRoutine {
    private record Visit(BlockPos feet,BlockPos fixture){}
    private final TribeNpc npc;
    private BlockPos focus,lastDestination;
    private Vec3 lastPosition;
    private long waitedUntil,stuckSince;
    private String duty="";
    public PaleVillageRoutine(TribeNpc npc){this.npc=npc;}
    private static boolean available(TribeNpc n){return n.pale()&&n.isAlive()&&!n.isNoAi()&&!n.hired()&&!n.trading()&&n.getTarget()==null&&!n.retreating&&!n.returningFromCombat&&n.raidTarget==null;}
    private List<TribeNpc> peers(ServerLevel w,boolean night){return CampLife.residents(w,npc.campId()).stream().filter(PaleVillageRoutine::available).filter(n->!night||!n.nightRest.hasBed()).sorted(Comparator.comparing((TribeNpc n)->night?!n.guard():!n.job().equals("craftsman")).thenComparing(n->n.getUUID().toString())).toList();}
    public boolean precise(){return npc.behavior.equals("archive_read")||npc.behavior.equals("research")||npc.behavior.startsWith("sentry_");}
    public boolean atDuty(){return npc.destination!=null&&npc.destination.distToCenterSqr(npc.position().add(0,.5,0))<=2.25;}
    public boolean look(){if(focus==null||!precise())return false;npc.getLookControl().setLookAt(focus.getX()+.5,focus.getY()+.7,focus.getZ()+.5);return true;}
    public static boolean standing(ServerLevel w,TribeNpc n,BlockPos at){
        if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null||!w.getFluidState(at).isEmpty()||!w.getFluidState(at.below()).isEmpty())return false;
        var floor=w.getBlockState(at.below());if(!floor.isFaceSturdy(w,at.below(),Direction.UP)||floor.is(Blocks.MAGMA_BLOCK)||floor.getBlock() instanceof CampfireBlock||floor.is(Blocks.CACTUS))return false;
        return w.noCollision(n,new AABB(at.getX()+.5-n.getBbWidth()/2,at.getY()+.01,at.getZ()+.5-n.getBbWidth()/2,at.getX()+.5+n.getBbWidth()/2,at.getY()+n.getBbHeight(),at.getZ()+.5+n.getBbWidth()/2));
    }
    private boolean reachable(BlockPos at){var path=npc.getNavigation().createPath(at,0);return path!=null&&path.canReach();}
    private boolean stuck(long now){
        if(lastPosition==null||!Objects.equals(lastDestination,npc.destination)||lastPosition.distanceToSqr(npc.position())>.09){lastPosition=npc.position();lastDestination=npc.destination;stuckSince=now;return false;}
        return now-stuckSince>=100;
    }
    private List<Visit> visits(ServerLevel w,CampLedger.Camp camp,String role){
        var result=new ArrayList<Visit>();var center=camp.sites().places().getOrDefault(role.equals("archive_read")?"archive":"laboratory",List.of());if(center.isEmpty())return result;
        var room=center.getFirst();
        var fixtures=role.equals("archive_read")?camp.sites().places().getOrDefault("archive_shelf",List.of()):java.util.stream.Stream.of("laboratory_research","laboratory_distiller","laboratory_spirit_still","laboratory_portal").flatMap(k->camp.sites().places().getOrDefault(k,List.of()).stream()).toList();
        for(var fixture:fixtures){
            if(Math.abs(fixture.getX()-room.getX())>7||Math.abs(fixture.getZ()-room.getZ())>7||w.getChunkSource().getChunkNow(fixture.getX()>>4,fixture.getZ()>>4)==null)continue;
            var state=w.getBlockState(fixture);if(state.isAir())continue;
            List<Direction> facing=state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)?List.of(state.getValue(BlockStateProperties.HORIZONTAL_FACING)):List.of(Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST);
            for(var direction:facing)for(int y=0;y>=-1;y--){var at=fixture.relative(direction).offset(0,y,0);if(standing(w,npc,at))result.add(new Visit(at,fixture));}
        }return result.stream().distinct().toList();
    }
    private boolean work(ServerLevel w,CampLedger.Camp camp,String role){
        long now=w.getGameTime();boolean same=duty.equals(role);if(!same){waitedUntil=0;focus=null;duty=role;}
        boolean arrived=atDuty();
        if(same&&arrived&&waitedUntil==0)waitedUntil=now+(role.equals("research")?80+npc.getRandom().nextInt(81):20+npc.getRandom().nextInt(31));
        if(!same||npc.destination==null||!standing(w,npc,npc.destination)||arrived&&now>=waitedUntil||!arrived&&stuck(now)){
            var choices=new ArrayList<>(visits(w,camp,role));Collections.shuffle(choices,new Random(npc.getRandom().nextLong()));int tried=0;Visit selected=null;
            for(var visit:choices){if(visit.feet.equals(npc.destination)||role.equals("research")&&visit.fixture.equals(focus)&&choices.size()>1)continue;if(tried++>=6)break;if(reachable(visit.feet)){selected=visit;break;}}
            if(selected==null)return wander(w,camp);
            npc.destination=selected.feet;focus=selected.fixture;waitedUntil=0;lastPosition=null;
        }
        npc.behavior=role;look();return true;
    }
    public boolean day(ServerLevel w,CampLedger.Camp camp){
        if(!available(npc)||w.isDarkOutside())return false;var peers=peers(w,false);int index=peers.indexOf(npc);
        if(index==0)return work(w,camp,"research");if(index==1)return work(w,camp,"archive_read");return wander(w,camp);
    }
    private Visit post(ServerLevel w,CampLedger.Camp camp,String room){
        var centers=camp.sites().places().getOrDefault(room,List.of());if(centers.isEmpty())return null;var center=centers.getFirst();
        var doors=camp.sites().places().getOrDefault("door",List.of()).stream().filter(p->p.distSqr(center)<100).sorted(Comparator.comparingDouble(p->p.distSqr(center))).toList();
        for(var door:doors){if(w.getChunkSource().getChunkNow(door.getX()>>4,door.getZ()>>4)==null)continue;var state=w.getBlockState(door);if(!(state.getBlock() instanceof DoorBlock))continue;var facing=state.getValue(DoorBlock.FACING);
            for(int sideways:new int[]{2,-2,3,-3})for(int distance:new int[]{2,3})for(int y:new int[]{0,-1,1}){var at=door.relative(facing,distance).relative(facing.getClockWise(),sideways).offset(0,y,0);if(standing(w,npc,at)&&reachable(at))return new Visit(at,at.relative(facing,4));}
        }return null;
    }
    public boolean night(ServerLevel w,CampLedger.Camp camp){
        if(!available(npc)||!w.isDarkOutside()||npc.nightRest.hasBed())return false;var peers=peers(w,true);int index=peers.indexOf(npc);String role=index==0?"sentry_archive":index==1?"sentry_laboratory":"night_patrol";
        if(index<0||index>1){wander(w,camp);npc.behavior="night_patrol";return true;}
        if(!duty.equals(role)||npc.destination==null||!standing(w,npc,npc.destination)||stuck(w.getGameTime())&&!atDuty()){var post=post(w,camp,index==0?"archive":"laboratory");if(post==null){wander(w,camp);npc.behavior="night_patrol";return true;}npc.destination=post.feet;focus=post.fixture;lastPosition=null;}
        duty=role;npc.behavior=role;look();return true;
    }
    public boolean wander(ServerLevel w,CampLedger.Camp camp){
        long now=w.getGameTime();boolean arrived=npc.destination!=null&&npc.destination.distToCenterSqr(npc.position().add(0,.5,0))<=4;
        if(!duty.equals("patrol")||npc.destination==null||arrived&&now>=waitedUntil||!arrived&&stuck(now)){
            BlockPos selected=null;int attempts=0,radius=Math.max(4,camp.sites().radius()-1);
            for(int i=0;i<32&&attempts<6;i++){int x=camp.home().getX()+npc.getRandom().nextInt(radius*2+1)-radius,z=camp.home().getZ()+npc.getRandom().nextInt(radius*2+1)-radius;
                if((x-camp.home().getX())*(x-camp.home().getX())+(z-camp.home().getZ())*(z-camp.home().getZ())>radius*radius)continue;
                for(int y=camp.home().getY()+3;y>=camp.home().getY()-4;y--){var at=new BlockPos(x,y,z);if(!standing(w,npc,at)||at.distToCenterSqr(npc.position())<9)continue;attempts++;if(reachable(at)){selected=at;break;}}if(selected!=null)break;
            }
            if(selected!=null){npc.destination=selected;lastPosition=null;waitedUntil=now+20+npc.getRandom().nextInt(31);}
            else {npc.destination=null;waitedUntil=now+20;}
        }
        duty="patrol";focus=null;npc.behavior=w.isDarkOutside()?"night_patrol":"patrol";return true;
    }
}
