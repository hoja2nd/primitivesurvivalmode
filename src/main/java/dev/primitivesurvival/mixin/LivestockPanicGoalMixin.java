package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.CalmLivestock;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PanicGoal.class)
public abstract class LivestockPanicGoalMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow protected boolean isRunning;
    @Inject(method={"canUse","canContinueToUse"},at=@At("HEAD"),cancellable=true)
    private void primitive$calm(CallbackInfoReturnable<Boolean> ci){
        if(!CalmLivestock.applies(mob))return;
        if(isRunning){mob.getNavigation().stop();mob.getMoveControl().setWait();}
        ci.setReturnValue(false);
    }
}
