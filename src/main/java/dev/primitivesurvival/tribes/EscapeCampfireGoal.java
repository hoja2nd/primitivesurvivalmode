package dev.primitivesurvival.tribes;

import dev.primitivesurvival.world.SurfaceCoverBlock;
import java.util.EnumSet;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Step out of a spreading fire, including one lit under an already stationary NPC. */
public final class EscapeCampfireGoal extends Goal {
    private final TribeNpc npc;
    private Vec3 exit;
    private int remaining;

    public EscapeCampfireGoal(TribeNpc npc){
        this.npc=npc;
        setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
    }

    static boolean flame(BlockState state){
        return state.getBlock() instanceof BaseFireBlock || state.is(BlockTags.FIRE) || SurfaceCoverBlock.burning(state);
    }

    static boolean hot(BlockState state){
        return flame(state) || CampfireBlock.isLitCampfire(state);
    }

    static boolean exposed(TribeNpc npc){
        var box=npc.getBoundingBox();
        var world=npc.level();
        var at=new BlockPos.MutableBlockPos();
        // Give open flames a little space. Villagers can still sit beside their campfire.
        for(int x=Mth.floor(box.minX-.3);x<=Mth.floor(box.maxX+.3);x++)
            for(int z=Mth.floor(box.minZ-.3);z<=Mth.floor(box.maxZ+.3);z++){
                if(!world.hasChunkAt(at.set(x,Mth.floor(box.minY),z)))continue;
                boolean underfoot=x<box.maxX && x+1>box.minX && z<box.maxZ && z+1>box.minZ;
                for(int y=Mth.floor(box.maxY-.001);y>=Mth.floor(box.minY)-2;y--){
                    at.set(x,y,z);
                    var state=world.getBlockState(at);
                    if(flame(state) || underfoot && CampfireBlock.isLitCampfire(state))return true;
                    if(y<=Mth.floor(box.minY) && state.isFaceSturdy(world,at,Direction.UP))break;
                }
            }
        return false;
    }

    @Override public boolean canUse(){return exposed(npc);}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public boolean canContinueToUse(){
        return exit!=null && remaining>0 && npc.position().distanceToSqr(exit)>.12 && safe(BlockPos.containing(exit));
    }

    private boolean safe(BlockPos pos){
        var w=npc.level();
        if(!w.hasChunkAt(pos))return false;
        var ground=w.getBlockState(pos.below());
        if(!ground.isFaceSturdy(w,pos.below(),Direction.UP) || hot(ground)
            || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS))return false;
        for(int y=0;y<2;y++){
            var s=w.getBlockState(pos.above(y));
            if(hot(s) || !s.getFluidState().isEmpty() || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.SWEET_BERRY_BUSH))return false;
        }
        return true;
    }

    private boolean besideFire(BlockPos pos){
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            var at=pos.offset(x,0,z);
            if(npc.level().hasChunkAt(at) && (flame(npc.level().getBlockState(at))
                    || flame(npc.level().getBlockState(at.above()))))return true;
        }
        return false;
    }

    @Override public void start(){
        exit=null;
        remaining=24;
        var w=npc.level();
        var origin=npc.blockPosition();
        double best=Double.MAX_VALUE;
        for(int r=1;r<=4 && best>(r-1)*(r-1);r++)
            for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
                for(int dy=1;dy>=-1;dy--){
                    var at=origin.offset(dx,dy,dz);
                    if(!safe(at))continue;
                    var stand=Vec3.atBottomCenterOf(at);
                    double score=npc.position().distanceToSqr(stand);
                    if(score>=best || npc.getNavigation() instanceof PenNavigation pen && pen.forbidden(stand.x,stand.y,stand.z))continue;
                    if(!w.noCollision(npc,npc.getBoundingBox().move(stand.subtract(npc.position()))))continue;
                    if(w.clip(new ClipContext(npc.position().add(0,.8,0),stand.add(0,.8,0),
                            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,npc)).getType()!=HitResult.Type.MISS)continue;
                    if(besideFire(at))score+=36;
                    if(score<best){best=score;exit=stand;}
                }
            }
        npc.getNavigation().stop();
        npc.escapingFire=exit!=null;
    }

    @Override public void tick(){
        if(exit==null)return;
        remaining--;
        npc.getLookControl().setLookAt(exit.x,exit.y+npc.getEyeHeight(),exit.z);
        npc.getNavigation().stop();
        npc.getMoveControl().setWantedPosition(exit.x,exit.y,exit.z,1.5);
        if(npc.horizontalCollision && npc.onGround())npc.getJumpControl().jump();
    }

    @Override public void stop(){
        npc.escapingFire=false;
        npc.getNavigation().stop();
        npc.getMoveControl().setWait();
        exit=null;
    }
}
