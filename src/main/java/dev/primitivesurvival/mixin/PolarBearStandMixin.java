package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.PolarBearBounds;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mirror the six-tick visual stand only for head targeting, without changing body physics. */
@Mixin(PolarBear.class)
public abstract class PolarBearStandMixin implements PolarBearBounds.StandingState {
    @Unique private float primitive$stand;
    @Override public float primitive$projectileStand(){return primitive$stand/6;}
    @Inject(method="tick",at=@At("TAIL"))
    private void primitive$standingHead(CallbackInfo ci){var bear=(PolarBear)(Object)this;if(!bear.level().isClientSide())primitive$stand=Math.clamp(primitive$stand+(bear.isStanding()?1:-1),0,6);}
}
