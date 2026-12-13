package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.AnimalBrain;
import dev.primitivesurvival.tribes.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Prevent idle owned livestock being pushed through an open pen, without teleporting them. */
@Mixin(Entity.class)
public abstract class LivestockPenCollisionMixin {
    @ModifyReturnValue(method="collide",at=@At("RETURN"))
    private Vec3 primitive$stayInPen(Vec3 move){
        if(!((Object)this instanceof Animal animal)||!(animal.level() instanceof ServerLevel world)||animal.isVehicle()||animal.isLeashed()||animal.getTarget()!=null)return move;
        var id=CampLivestock.owner(animal);if(id==null)return move;var brain=AnimalBrain.get(animal);if(brain!=null&&brain.state()!=AnimalBrain.State.ROAM)return move;
        var camp=CampLedger.get(world).get(id);if(camp==null||camp.destroyed())return move;var pen=PenNavigation.pen(id,camp);
        if(pen==null||!pen.horizontal(animal.getX(),animal.getZ(),-.5))return move;
        var out=pen.out();var right=out.getClockWise();double x=animal.getX()-pen.centre().getX()-.5,z=animal.getZ()-pen.centre().getZ()-.5;
        double side=x*right.getStepX()+z*right.getStepZ(),front=x*out.getStepX()+z*out.getStepZ();
        double sideways=primitive$clip(move.x*right.getStepX()+move.z*right.getStepZ(),side,Math.max(.1,4-animal.getBbWidth()/2));
        double forward=primitive$clip(move.x*out.getStepX()+move.z*out.getStepZ(),front,Math.max(.1,5-animal.getBbWidth()/2));
        return new Vec3(sideways*right.getStepX()+forward*out.getStepX(),move.y,sideways*right.getStepZ()+forward*out.getStepZ());
    }
    @org.spongepowered.asm.mixin.Unique
    private static double primitive$clip(double movement,double position,double limit){return movement>0?Math.max(0,Math.min(movement,limit-position)):Math.min(0,Math.max(movement,-limit-position));}
}
