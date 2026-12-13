package dev.primitivesurvival.mixin;
import dev.primitivesurvival.mounts.Mounts;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Player.class)
public abstract class MountedAttackMixin {
    @Inject(method="cannotAttack",at=@At("HEAD"),cancellable=true)
    private void primitive$skipOwnMount(Entity target,CallbackInfoReturnable<Boolean> ci){var p=(Player)(Object)this;if(p.getVehicle()==target&&Mounts.supports(target))ci.setReturnValue(true);}
}
