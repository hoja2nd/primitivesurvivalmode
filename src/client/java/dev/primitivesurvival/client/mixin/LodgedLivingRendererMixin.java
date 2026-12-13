package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.LodgedProjectileLayer;
import dev.primitivesurvival.client.LodgedProjectiles;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LodgedLivingRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
    @Shadow protected abstract boolean addLayer(RenderLayer<S, M> layer);

    @Inject(method = "<init>", at = @At("TAIL"))
    @SuppressWarnings("unchecked")
    private void primitive$addProjectiles(EntityRendererProvider.Context context, M model, float shadow, CallbackInfo ci) {
        var renderer = (LivingEntityRenderer<T, S, M>) (Object) this;
        addLayer(new LodgedProjectileLayer<>(renderer, context));
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void primitive$extractProjectiles(T entity, S state, float tick, CallbackInfo ci) {
        LodgedProjectiles.extract(entity, state);
    }
}
