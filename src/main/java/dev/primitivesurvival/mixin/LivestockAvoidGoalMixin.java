package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.CalmLivestock;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvoidEntityGoal.class)
public abstract class LivestockAvoidGoalMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Inject(method="canUse",at=@At("HEAD"),cancellable=true)
    private void primitive$noAvoid(CallbackInfoReturnable<Boolean> ci){if(CalmLivestock.applies(mob))ci.setReturnValue(false);}
    @Inject(method="canContinueToUse",at=@At("HEAD"),cancellable=true)
    private void primitive$endAvoid(CallbackInfoReturnable<Boolean> ci){if(CalmLivestock.applies(mob)){mob.getNavigation().stop();mob.getMoveControl().setWait();ci.setReturnValue(false);}}
}
