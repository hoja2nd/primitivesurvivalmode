package dev.primitivesurvival.entities;

import dev.primitivesurvival.world.Foliage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.*;

/** Foliage is transparent only to aggressive animals sensing a player; walls stay solid. */
public final class AnimalSight {
    public static boolean canSee(Mob observer,Entity target){
        if(observer.hasLineOfSight(target))return true;
        var profile=AnimalAIConfig.get(AnimalBrain.id(observer));
        if(!(target instanceof Player)||profile==null||!(profile.has("territorial")||profile.has("predator"))
            ||observer.level()!=target.level()||observer.distanceToSqr(target)>128*128)return false;
        var ray=new ClipContext(observer.getEyePosition(),target.getEyePosition(),ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,observer){
            @Override public VoxelShape getBlockShape(BlockState state,BlockGetter level,BlockPos pos){
                return Foliage.leaves(state)||state.getBlock() instanceof VegetationBlock||state.getBlock() instanceof VineBlock?Shapes.empty():super.getBlockShape(state,level,pos);
            }
        };
        return observer.level().clip(ray).getType()==HitResult.Type.MISS;
    }
}
