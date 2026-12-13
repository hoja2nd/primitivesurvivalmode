package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.LodgedProjectiles;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class LodgedEntityRenderMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void primitive$skipAttachedProjectile(Entity entity, Frustum frustum, double x, double y, double z, float tick,
                                                CallbackInfoReturnable<Boolean> ci) {
        if (LodgedProjectiles.renderOnHost(entity)) ci.setReturnValue(false);
    }
}
