package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.AnimalBrain;
import dev.primitivesurvival.tribes.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Idle owned livestock may enter their pen, but never choose a path back out of its open gate. */
@Mixin(WalkNodeEvaluator.class)
public abstract class LivestockPenPathMixin {
    @Unique private PenNavigation.Pen primitive$pen;
    @Inject(method="prepare",at=@At("TAIL"))
    private void primitive$contain(PathNavigationRegion region,Mob mob,CallbackInfo ci){
        primitive$pen=null;
        if(!(mob instanceof Animal animal)||!(mob.level() instanceof ServerLevel w)||animal.isVehicle()||animal.isLeashed()||animal.getTarget()!=null)return;
        var own=CampLivestock.owner(animal);if(own==null)return;var brain=AnimalBrain.get(animal);if(brain!=null&&brain.state()!=AnimalBrain.State.ROAM)return;
        var camp=CampLedger.get(w).get(own);if(camp==null||camp.destroyed())return;var pen=PenNavigation.pen(own,camp);
        if(pen!=null&&pen.horizontal(animal.getX(),animal.getZ(),-.5))primitive$pen=pen;
    }
    @Inject(method="getPathTypeOfMob",at=@At("HEAD"),cancellable=true)
    private void primitive$noExit(PathfindingContext context,int x,int y,int z,Mob mob,CallbackInfoReturnable<PathType> ci){
        if(primitive$pen!=null&&!primitive$pen.horizontal(x+.5,z+.5,-.5))ci.setReturnValue(PathType.BLOCKED);
    }
}
