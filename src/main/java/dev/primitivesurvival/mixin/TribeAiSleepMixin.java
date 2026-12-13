package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.TribeNpc;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Mob.class)
public abstract class TribeAiSleepMixin {
    @Inject(method="serverAiStep",at=@At("HEAD"),cancellable=true)
    private void primitive$distantCamp(CallbackInfo ci){if((Object)this instanceof TribeNpc n&&!n.activeCampAi())ci.cancel();}
}
