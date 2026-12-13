package dev.primitivesurvival.mixin;
import dev.primitivesurvival.mounts.*;
import net.minecraft.world.entity.animal.camel.Camel;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep the native camel dash, pose and cooldown checks when reins supply riding control. */
@Mixin(Camel.class)
public abstract class CamelReinsMixin {
    @ModifyExpressionValue(method="onPlayerJump",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/animal/camel/Camel;isSaddled()Z"))
    private boolean primitive$reinsDash(boolean saddle){return saddle||Mounts.supports((Camel)(Object)this)&&((MountAccess)this).primitive$hasReins();}
}
