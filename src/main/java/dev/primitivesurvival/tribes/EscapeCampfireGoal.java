package dev.primitivesurvival.tribes;

import dev.primitivesurvival.world.SurfaceCoverBlock;
import java.util.EnumSet;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Step out of a spreading fire, including one lit under an already stationary NPC. */
public final class EscapeCampfireGoal extends Goal {
    private final TribeNpc npc;
    private FireEscapeRoute route;
    private int lastIndex,stalled;
    private long retry;

    public EscapeCampfireGoal(TribeNpc npc){
        this.npc=npc;
        setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
    }

    static boolean flame(BlockState state){
        return state.getBlock() instanceof BaseFireBlock || state.is(BlockTags.FIRE) || SurfaceCoverBlock.burning(state);
    }

    static boolean hot(BlockState state){
        return flame(state) || CampfireBlock.isLitCampfire(state) || state.is(Blocks.LAVA) || state.is(Blocks.LAVA_CAULDRON);
    }

    static boolean exposed(TribeNpc npc){
        var box=npc.getBoundingBox();
        var world=npc.level();
        var at=new BlockPos.MutableBlockPos();
        // Keep the alarm narrower than the clearance of a centred adjacent path.
        // Otherwise pursuit along that path restarts evacuation on every pass.
        double margin=npc.isSleeping()?.3:.08;
        for(int x=Mth.floor(box.minX-margin);x<=Mth.floor(box.maxX+margin);x++)
            for(int z=Mth.floor(box.minZ-margin);z<=Mth.floor(box.maxZ+margin);z++){
                if(!world.hasChunkAt(at.set(x,Mth.floor(box.minY),z)))continue;
                boolean underfoot=x<box.maxX && x+1>box.minX && z<box.maxZ && z+1>box.minZ;
                for(int y=Mth.floor(box.maxY-.001)+(npc.isSleeping()?1:0);y>=Mth.floor(box.minY)-2;y--){
                    at.set(x,y,z);
                    var state=world.getBlockState(at);
                    if(flame(state) || state.is(Blocks.LAVA) || underfoot && (hot(state) || state.is(Blocks.MAGMA_BLOCK)))return true;
                    if(y<=Mth.floor(box.minY) && state.isFaceSturdy(world,at,Direction.UP))break;
                }
            }
        return false;
    }

    private boolean plan(){
        if(!(npc.level() instanceof ServerLevel world))return false;
        if(!FireEscapeRoute.available(world)){
            retry=world.getGameTime()+1+(npc.getId()&3);
            return false;
        }
        route=FireEscapeRoute.find(npc,world);
        if(route==null){
            retry=world.getGameTime()+10+(npc.getId()&7);
            return false;
        }
        return true;
    }

    @Override public boolean canUse(){
        return npc.level().getGameTime()>=retry && exposed(npc) && plan();
    }
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public boolean canContinueToUse(){return route!=null && !route.path.isDone();}

    @Override public void start(){
        npc.nightRest.wake();
        npc.escapingFire=true;
        follow();
    }

    private void follow(){
        var nav=npc.getNavigation();
        nav.stop();
        npc.getMoveControl().setWait();
        if(!nav.moveTo(route.path,1.35)){stop();return;}
        lastIndex=-1;
    }

    @Override public void tick(){
        if(route==null || route.path.isDone())return;
        var nav=npc.getNavigation();
        int index=route.path.getNextNodeIndex();
        if(lastIndex!=index){
            lastIndex=index;
            stalled=0;
        }
        // Check the imminent steps every tick and stagger the rest of the route.
        if(nav.getPath()!=route.path || ++stalled>20 || route.changed(npc.level(),(npc.tickCount+npc.getId())%4==0)){
            nav.stop();
            npc.getMoveControl().setWait();
            if(stalled>20 || !plan()){
                if(stalled>20)retry=npc.level().getGameTime()+10;
                stop();
                return;
            }
            follow();
            if(route==null)return;
        }
        var next=route.path.getNextNodePos();
        if(npc.level().getBlockState(next).getBlock() instanceof DoorBlock && npc.distanceToSqr(Vec3.atCenterOf(next))<5)
            CampDoors.open(npc,next);
        npc.getLookControl().setLookAt(next.getX()+.5,next.getY()+npc.getEyeHeight(),next.getZ()+.5);
    }

    @Override public void stop(){
        if(npc.escapingFire){
            npc.getNavigation().stop();
            npc.getMoveControl().setWait();
            npc.escapingFire=false;
        }
        route=null;
    }
}
