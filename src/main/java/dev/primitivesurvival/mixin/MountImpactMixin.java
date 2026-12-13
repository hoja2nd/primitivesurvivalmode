package dev.primitivesurvival.mixin;

import dev.primitivesurvival.mounts.MountImpacts;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MountImpactMixin {
    @Unique private Vec3 primitive$previousMountedPosition;
    @Unique private java.util.UUID primitive$previousRider;
    @Inject(method="tick",at=@At("TAIL"))
    private void primitive$impact(CallbackInfo ci){
        var mob=(Mob)(Object)this;
        if(mob.level().isClientSide()||!(mob.getFirstPassenger() instanceof net.minecraft.world.entity.LivingEntity rider)){primitive$previousMountedPosition=null;primitive$previousRider=null;return;}
        // Player-controlled vehicles move in accepted network packets between entity ticks.
        if(primitive$previousMountedPosition!=null&&rider.getUUID().equals(primitive$previousRider))MountImpacts.moved(mob,mob.position().subtract(primitive$previousMountedPosition));
        primitive$previousMountedPosition=mob.position();primitive$previousRider=rider.getUUID();
    }
}
