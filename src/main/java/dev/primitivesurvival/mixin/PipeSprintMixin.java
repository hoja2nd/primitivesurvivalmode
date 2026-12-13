package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tobacco.Tobacco;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LivingEntity.class)
public abstract class PipeSprintMixin {
    @Inject(method="setSprinting",at=@At("HEAD"),cancellable=true)
    private void primitive$walkWhileSmoking(boolean sprint,CallbackInfo ci){if(sprint&&!((LivingEntity)(Object)this).isPassenger()&&Tobacco.inhaling((LivingEntity)(Object)this))ci.cancel();}
}
