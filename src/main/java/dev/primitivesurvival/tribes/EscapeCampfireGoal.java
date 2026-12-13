package dev.primitivesurvival.tribes;
import java.util.EnumSet;
import net.minecraft.core.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
/** Local emergency movement preempts work/combat; no teleports or remote searches. */
public final class EscapeCampfireGoal extends Goal {
    private final TribeNpc npc;private Vec3 exit;
    public EscapeCampfireGoal(TribeNpc npc){this.npc=npc;setFlags(EnumSet.of(Flag.MOVE,Flag.JUMP));}
    private boolean hot(BlockPos pos){var s=npc.level().getBlockState(pos);return s.getBlock() instanceof CampfireBlock&&s.getValue(BlockStateProperties.LIT);}
    private boolean burningFootprint(){var box=npc.getBoundingBox();for(int x=(int)Math.floor(box.minX);x<=(int)Math.floor(box.maxX);x++)for(int z=(int)Math.floor(box.minZ);z<=(int)Math.floor(box.maxZ);z++)for(int y=(int)Math.floor(box.minY);y>=(int)Math.floor(box.minY-2);y--){var at=new BlockPos(x,y,z);if(hot(at))return true;if(y<(int)Math.floor(box.minY)&&npc.level().getBlockState(at).isFaceSturdy(npc.level(),at,Direction.UP))break;}return false;}
    @Override public boolean canUse(){return burningFootprint();}
    @Override public boolean canContinueToUse(){return burningFootprint()&&exit!=null;}
    @Override public void start(){exit=null;var origin=npc.blockPosition();double best=Double.MAX_VALUE;for(int r=1;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;for(int dy=1;dy>=-1;dy--){var at=origin.offset(dx,dy,dz);if(!npc.level().hasChunkAt(at)||hot(at)||hot(at.below())||!npc.level().getFluidState(at).isEmpty()||!npc.level().getBlockState(at.below()).isFaceSturdy(npc.level(),at.below(),Direction.UP))continue;var stand=Vec3.atBottomCenterOf(at);var shape=npc.getBoundingBox().move(stand.subtract(npc.position()));if(!npc.level().noCollision(npc,shape)||npc.getNavigation() instanceof PenNavigation pen&&pen.forbidden(stand.x,stand.y,stand.z))continue;if(npc.level().clip(new net.minecraft.world.level.ClipContext(npc.position().add(0,.8,0),stand.add(0,.8,0),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,npc)).getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;double distance=npc.position().distanceToSqr(stand);if(distance<best){best=distance;exit=stand;}}}npc.getNavigation().stop();}
    @Override public void tick(){if(exit==null)return;npc.getLookControl().setLookAt(exit.x,exit.y+npc.getEyeHeight(),exit.z);npc.getNavigation().stop();npc.getMoveControl().setWantedPosition(exit.x,exit.y,exit.z,1.5);if(npc.horizontalCollision&&npc.onGround())npc.getJumpControl().jump();}
    @Override public void stop(){npc.getNavigation().stop();exit=null;}
}
