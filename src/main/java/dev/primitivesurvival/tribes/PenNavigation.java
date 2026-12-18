package dev.primitivesurvival.tribes;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.*;

/** Native routes avoid registered pens; an old occupant walks out through the real gate. */
public final class PenNavigation extends GroundPathNavigation {
    public record Pen(UUID camp,BlockPos centre,BlockPos gate,Direction out){
        public boolean horizontal(double x,double z,double margin){var right=out.getClockWise();double dx=x-centre.getX()-.5,dz=z-centre.getZ()-.5;return Math.abs(dx*right.getStepX()+dz*right.getStepZ())<4.5+margin&&Math.abs(dx*out.getStepX()+dz*out.getStepZ())<5.5+margin;}
        public boolean contains(double x,double y,double z,double margin){var right=out.getClockWise();double dx=x-centre.getX()-.5,dz=z-centre.getZ()-.5;return Math.abs(dx*right.getStepX()+dz*right.getStepZ())<4.5+margin&&Math.abs(dx*out.getStepX()+dz*out.getStepZ())<5.5+margin&&y>=centre.getY()-16&&y<=Math.max(centre.getY(),gate.getY())+16;}
        public boolean inside(Animal a){var right=out.getClockWise();double dx=a.getX()-centre.getX()-.5,dz=a.getZ()-centre.getZ()-.5,r=a.getBbWidth()/2;return Math.abs(dx*right.getStepX()+dz*right.getStepZ())<3.8-r&&Math.abs(dx*out.getStepX()+dz*out.getStepZ())<4.8-r;}
        public BlockPos stand(ServerLevel w,int steps){var p=gate.relative(out,steps);if(w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null)return p;for(int y=gate.getY()+3;y>=gate.getY()-12;y--){var at=new BlockPos(p.getX(),y,p.getZ());if(w.isEmptyBlock(at)&&w.isEmptyBlock(at.above())&&w.getBlockState(at.below()).isFaceSturdy(w,at.below(),Direction.UP)&&w.getFluidState(at).isEmpty())return at;}return p;}
    }
    private List<Pen> pens=List.of();private long nextScan,nextClose;private Vec3 scanned=Vec3.ZERO;private Pen pendingClose;
    public PenNavigation(Mob mob,Level level){super(mob,level);}
    public static Pen pen(UUID id,CampLedger.Camp camp){var sites=camp.sites();if(!sites.places().containsKey("pen"))return null;var p=sites.first("pen",camp.home());var gate=sites.first("pen_gate",p.south(5));var d=Direction.getApproximateNearest(gate.getX()-p.getX(),0,gate.getZ()-p.getZ());return new Pen(id,p,gate,d);}
    public List<Pen> pens(){if(!(mob instanceof TribeNpc n)||n.barbarian()||n.legacy()||!(level instanceof ServerLevel w))return List.of();long now=w.getGameTime();if(now>=nextScan||scanned.distanceToSqr(mob.position())>256){nextScan=now+20;scanned=mob.position();var rows=new ArrayList<Pen>();for(var c:CampLedger.get(w).territoriesNear(w,mob.position(),80)){var s=c.sites();if(!s.places().containsKey("pen"))continue;var p=s.first("pen",c.home());var gate=s.first("pen_gate",p.south(5));rows.add(new Pen(null,p,gate,Direction.getApproximateNearest(gate.getX()-p.getX(),0,gate.getZ()-p.getZ())));}pens=List.copyOf(rows);}return pens;}
    public boolean forbidden(double x,double y,double z){return pens().stream().anyMatch(p->p.contains(x,y,z,mob.getBbWidth()/2));}
    private Pen occupied(){return pens().stream().filter(p->p.contains(mob.getX(),mob.getY(),mob.getZ(),-.5-mob.getBbWidth()/2)).findFirst().orElse(null);}
    public BlockPos exit(){var p=occupied();return p!=null&&level instanceof ServerLevel w?p.stand(w,3):null;}
    private static boolean nearGate(LivingEntity actor,BlockPos gate){double dx=actor.getX()-gate.getX()-.5,dz=actor.getZ()-gate.getZ()-.5;return dx*dx+dz*dz<=2.25*2.25&&Math.abs(actor.getY()-gate.getY())<=2;}
    public void open(Pen pen){if(!nearGate(mob,pen.gate)||!(level instanceof ServerLevel w)||w.getChunkSource().getChunkNow(pen.gate.getX()>>4,pen.gate.getZ()>>4)==null)return;var s=w.getBlockState(pen.gate);if(s.getBlock() instanceof FenceGateBlock&&!s.getValue(FenceGateBlock.OPEN)){w.setBlock(pen.gate,s.setValue(FenceGateBlock.OPEN,true),3);pendingClose=pen;}}
    @Override public void tick(){
        if(!evacuating() && path!=null && !path.isDone()){
            var step=path.getNextNodePos();
            if(!level.hasChunkAt(step) || EscapeCampfireGoal.hot(level.getBlockState(step)) || EscapeCampfireGoal.hot(level.getBlockState(step.above()))){
                stop();
                mob.getMoveControl().setWait();
            }
        }
        super.tick();if(pendingClose==null||!(level instanceof ServerLevel w)||w.getGameTime()<nextClose)return;
        nextClose=w.getGameTime()+20;var p=pendingClose;
        if(w.getChunkSource().getChunkNow(p.gate.getX()>>4,p.gate.getZ()>>4)==null)return;
        var s=w.getBlockState(p.gate);
        if(!(s.getBlock() instanceof FenceGateBlock)||!s.getValue(FenceGateBlock.OPEN)){pendingClose=null;return;}
        if(!w.getEntitiesOfClass(TribeNpc.class,new AABB(p.gate).inflate(3),n->n.isAlive()&&nearGate(n,p.gate)).isEmpty()||!w.getEntitiesOfClass(LivingEntity.class,new AABB(p.gate).inflate(.6),LivingEntity::isAlive).isEmpty())return;
        // A distant stray must not hold the gate open for every animal still inside.
        boolean entering=w.getEntitiesOfClass(Animal.class,new AABB(p.gate).inflate(3),a->{var own=CampLivestock.get(a);return a.isAlive()&&own!=null&&(p.camp!=null?p.camp.equals(own.camp):p.centre.equals(own.pen))&&!p.inside(a);}).stream().findAny().isPresent();
        if(!entering&&!PenExitQueue.pending(w,p)){w.setBlock(p.gate,s.setValue(FenceGateBlock.OPEN,false),3);pendingClose=null;}
    }
    private boolean evacuating(){return mob instanceof TribeNpc npc && npc.escapingFire;}

    // An ordinary recomputation would discard the escape cost and refuse even the only exit.
    @Override public void recomputePath(){
        if(evacuating())hasDelayedRecomputation=false;
        else super.recomputePath();
    }

    @Override protected void followThePath(){
        if(!evacuating()){super.followThePath();return;}
        // Reach the centre before turning. Vanilla corner cutting can clip fire on the inside.
        var next=path.getNextNodePos();
        boolean last=path.getNextNodeIndex()+1==path.getNodeCount();
        double reach=last?.4:.2;
        if(Math.abs(mob.getX()-next.getX()-.5)<reach && Math.abs(mob.getZ()-next.getZ()-.5)<reach
                && Math.abs(mob.getY()-next.getY())<1)path.advance();
        doStuckDetection(getTempMobPos());
    }

    @Override protected PathFinder createPathFinder(int max){
        nodeEvaluator=new CampWalk(false);
        return new PathFinder(nodeEvaluator,max);
    }

    WalkNodeEvaluator escapeEvaluator(){
        var walk=new CampWalk(true);
        walk.setCanOpenDoors(true);
        walk.setCanPassDoors(true);
        return walk;
    }

    private final class CampWalk extends WalkNodeEvaluator {
        private final boolean escape;
        private List<Pen> blocked=List.of();
        CampWalk(boolean escape){this.escape=escape;}

        @Override public void prepare(PathNavigationRegion region,Mob entity){
            super.prepare(region,entity);
            blocked=pens().stream().filter(p->!p.contains(entity.getX(),entity.getY(),entity.getZ(),entity.getBbWidth()/2)).toList();
        }

        @Override public PathType getPathTypeOfMob(PathfindingContext context,int x,int y,int z,Mob entity){
            for(var p:blocked)if(p.contains(x+.5,y,z+.5,entity.getBbWidth()/2))return PathType.BLOCKED;
            return super.getPathTypeOfMob(context,x,y,z,entity);
        }

        @Override public PathType getPathType(PathfindingContext context,int x,int y,int z){
            var pos=new BlockPos(x,y,z);
            var state=context.getBlockState(pos);
            var type=EscapeCampfireGoal.flame(state)?PathType.FIRE:super.getPathType(context,x,y,z);
            if(!escape || type!=PathType.FIRE)return type;
            // Only this evaluator prices fire separately. Never turn solid magma into air,
            // or treat a suspended wall flame as a floor.
            if(state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.LAVA_CAULDRON))return PathType.BLOCKED;
            var below=pos.below();
            return context.getBlockState(below).getCollisionShape(context.level(),below).isEmpty()
                ? PathType.OPEN : PathType.WALKABLE;
        }
    }
    public Goal exitGoal(){return new Goal(){Pen leaving;long next;{setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}@Override public boolean canUse(){leaving=occupied();return leaving!=null;}@Override public boolean canContinueToUse(){return leaving!=null&&(leaving.contains(mob.getX(),mob.getY(),mob.getZ(),mob.getBbWidth()/2)||nearGate(mob,leaving.gate));}@Override public void start(){mob.stopRiding();PenNavigation.this.stop();if(mob instanceof TribeNpc n&&level instanceof ServerLevel)PenExitQueue.join(n,leaving);next=0;}@Override public void tick(){if(!(level instanceof ServerLevel w)||w.getGameTime()<next)return;next=w.getGameTime()+10;if(mob instanceof TribeNpc n&&!PenExitQueue.acquire(n,leaving)){var wait=leaving.stand(w,-3).relative(leaving.out.getClockWise(),(mob.getId()%2==0?1:-1)*2);moveTo(createPath(wait,0),1);return;}open(leaving);var state=w.getBlockState(leaving.gate);boolean closed=state.getBlock() instanceof FenceGateBlock&&!state.getValue(FenceGateBlock.OPEN);var dest=leaving.stand(w,closed?-1:3);moveTo(createPath(dest,0),1);}@Override public void stop(){PenNavigation.this.stop();if(leaving!=null&&mob instanceof TribeNpc n&&level instanceof ServerLevel)PenExitQueue.leave(n,leaving);leaving=null;}};}
}
