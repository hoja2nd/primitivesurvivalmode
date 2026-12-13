package dev.primitivesurvival.mixin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractPiglin.class,Hoglin.class})
public abstract class NoZombificationMixin {
    @Inject(method="isConverting",at=@At("HEAD"),cancellable=true)
    private void primitive$stayAlive(CallbackInfoReturnable<Boolean> cir){cir.setReturnValue(false);}
}
