package dev.primitivesurvival.tribes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.*;

/** A bounded, multi-goal walk over vanilla's terrain, step and door neighbours. */
final class FireEscapeRoute {
    private static final int LIMIT=16, MAX_VISITS=1280;
    private static final Map<ServerLevel,Budget> BUDGETS=new WeakHashMap<>();
    private static final class Budget {
        long tick=-1;
        int searches,visits;
    }

    // Server thread only. Defer the next search rather than interrupting a villager mid-search.
    static boolean available(ServerLevel world){
        var budget=BUDGETS.computeIfAbsent(world,w->new Budget());
        if(budget.tick!=world.getGameTime()){
            budget.tick=world.getGameTime();
            budget.searches=budget.visits=0;
        }
        return budget.visits<MAX_VISITS && budget.searches<48;
    }

    static int heat(BlockState state){
        if(state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.LAVA_CAULDRON))return 12;
        if(state.is(Blocks.SOUL_FIRE) || state.is(Blocks.SOUL_CAMPFIRE) && CampfireBlock.isLitCampfire(state))return 4;
        if(EscapeCampfireGoal.hot(state))return 2;
        if(state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.POWDER_SNOW))return 1;
        return 0;
    }

    // Include the full vertical sweep when stepping up or dropping down.
    private static int risk(Level level,BlockPos from,BlockPos to){
        if(!level.hasChunkAt(to))return Integer.MAX_VALUE;
        int top=Math.max(from.getY(),to.getY())+1;
        int cost=heat(level.getBlockState(to.below()));
        var pos=to.mutable();
        for(int y=to.getY();y<=top;y++)cost=Math.max(cost,heat(level.getBlockState(pos.setY(y))));
        if(to.getY()>from.getY()){
            if(!level.hasChunkAt(from))return Integer.MAX_VALUE;
            cost=Math.max(cost,heat(level.getBlockState(from.above(2))));
        }
        return cost;
    }

    private static boolean clear(Level level,BlockPos pos){
        var at=new BlockPos.MutableBlockPos();
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            if(dx==0 && dz==0)continue;
            at.setWithOffset(pos,dx,0,dz);
            if(!level.hasChunkAt(at))return false;
            for(int dy=-1;dy<=1;dy++)if(heat(level.getBlockState(at.setY(pos.getY()+dy)))>0)return false;
        }
        return true;
    }

    private static boolean landing(Level level,BlockPos pos){
        var floor=pos.below();
        return level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)
            && !(level.getBlockState(pos).getBlock() instanceof DoorBlock)
            && level.getFluidState(pos).isEmpty();
    }

    private record Step(Node node,Step previous,int damage,int radius,int distance,int exposure){}
    // Exhaust safe routes before accepting any damage. Each larger ring reuses the previous frontier.
    private static final Comparator<Step> ORDER=Comparator.comparingInt(Step::damage)
        .thenComparingInt(Step::radius).thenComparingInt(Step::distance);

    final Path path;
    private final BlockPos origin;
    private final int[] exposure;
    private final boolean buffered;

    private FireEscapeRoute(Step end,boolean buffered){
        var nodes=new ArrayList<Node>();
        this.buffered=buffered;
        exposure=new int[end.distance];
        Step step=end;
        while(step.previous!=null){
            nodes.add(step.node);
            exposure[step.distance-1]=step.exposure;
            step=step.previous;
        }
        origin=step.node.asBlockPos();
        Collections.reverse(nodes);
        path=new Path(nodes,end.node.asBlockPos(),true);
    }

    boolean changed(Level level,boolean full){
        int first=path.getNextNodeIndex(),count=path.getNodeCount();
        var from=first==0?origin:path.getNodePos(first-1);
        for(int i=first;i<(full?count:Math.min(count,first+2));i++){
            var to=path.getNodePos(i);
            if(risk(level,from,to)>exposure[i])return true;
            if(level.getBlockState(to.below()).getCollisionShape(level,to.below()).isEmpty())return true;
            from=to;
        }
        return full && buffered && !clear(level,path.getTarget());
    }

    static FireEscapeRoute find(TribeNpc npc,ServerLevel level){
        var budget=BUDGETS.get(level);
        budget.searches++;
        var origin=npc.blockPosition();
        var walk=((PenNavigation)npc.getNavigation()).escapeEvaluator();
        // PathNavigationRegion snapshots existing chunks with getChunkNow, without requesting tickets.
        int pad=LIMIT+2;
        walk.prepare(new PathNavigationRegion(level,origin.offset(-pad,-pad,-pad),origin.offset(pad,pad,pad)),npc);
        try{
            var open=new PriorityQueue<>(ORDER);
            var best=new IdentityHashMap<Node,Step>();
            var neighbors=new Node[8];
            var start=new Step(walk.getStart(),null,0,4,0,0);
            open.add(start);
            best.put(start.node,start);
            Step fallback=null;
            int visited=0;
            while(!open.isEmpty() && visited<MAX_VISITS){
                var step=open.remove();
                var node=step.node;
                if(best.get(node)!=step || node.closed)continue;
                // A cool foothold beside a fire is preferable to crossing one for more space.
                if(fallback!=null && step.damage>fallback.damage)break;
                node.closed=true;
                visited++;
                budget.visits++;
                var at=node.asBlockPos();
                if(step!=start && step.exposure==0 && landing(level,at)){
                    if(clear(level,at))return new FireEscapeRoute(step,true);
                    if(fallback==null)fallback=step;
                }
                int count=walk.getNeighbors(neighbors,node);
                for(int i=0;i<count;i++){
                    var next=neighbors[i];
                    // A diagonal between burning cells can catch the NPC's shoulders.
                    if(next.costMalus<0 || next.x!=node.x && next.z!=node.z)continue;
                    var to=next.asBlockPos();
                    int d=origin.distChessboard(to);
                    if(d>LIMIT || !level.hasChunkAt(to) || !level.getWorldBorder().isWithinBounds(to))continue;
                    if(level.getBlockState(to.below()).getCollisionShape(level,to.below()).isEmpty())continue;
                    int cost=risk(level,at,to);
                    if(cost==Integer.MAX_VALUE)continue;
                    int radius=Math.max(step.radius,d<=4?4:d<=8?8:16);
                    var candidate=new Step(next,step,step.damage+cost,radius,step.distance+1,cost);
                    var old=best.get(next);
                    if(old==null || ORDER.compare(candidate,old)<0){
                        best.put(next,candidate);
                        open.add(candidate);
                    }
                }
            }
            if(fallback==null || risk(level,origin,origin)==0 && fallback.damage>0)return null;
            return new FireEscapeRoute(fallback,false);
        }finally{walk.done();}
    }
}
