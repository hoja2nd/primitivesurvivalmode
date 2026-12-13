package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.DimensionRules;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityType.class)
public abstract class DimensionEntityMixin {
    @Inject(method="create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnRequest;)Lnet/minecraft/world/entity/Entity;",at=@At("HEAD"),cancellable=true)
    private void primitive$ecology(Level level,EntitySpawnRequest request,CallbackInfoReturnable<Entity> cir) {
        if (!level.isClientSide() && DimensionRules.deny(level,(EntityType<?>)(Object)this,request.reason())) cir.setReturnValue(null);
    }
}
