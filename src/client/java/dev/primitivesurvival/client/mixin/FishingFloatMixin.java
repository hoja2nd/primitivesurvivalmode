package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.TackleHookRenderState;
import dev.primitivesurvival.equipment.FishingTackle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHookRenderer.class)
abstract class FishingFloatMixin {
    @Unique private static final RenderType PRIMITIVE_FLOAT = RenderTypes.entityCutoutCull(
        Identifier.parse("primitive_survival:textures/entity/fishing/fishing_float.png"));
    @Unique private static final RenderType PRIMITIVE_FLOAT_WITH_SINKER = RenderTypes.entityCutoutCull(
        Identifier.parse("primitive_survival:textures/entity/fishing/fishing_float_only.png"));

    @ModifyExpressionValue(method = "createRenderState()Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;",
        at = @At(value = "NEW", target = "net/minecraft/client/renderer/entity/state/FishingHookRenderState"))
    private FishingHookRenderState primitive$createTackleState(FishingHookRenderState original) {
        return new TackleHookRenderState();
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/FishingHook;"
        + "Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;F)V", at = @At("TAIL"))
    private void primitive$extractTackle(FishingHook hook, FishingHookRenderState state, float partialTicks, CallbackInfo ci) {
        var renderState = (TackleHookRenderState) state;
        int tackle = ((FishingTackle.Cast) hook).primitive$tackle();
        renderState.hasFloat = FishingTackle.has(tackle, FishingTackle.FLOAT);
        renderState.hasSinker = FishingTackle.has(tackle, FishingTackle.SINKER);
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;"
        + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
        + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"))
    private void primitive$drawEquippedFloat(SubmitNodeCollector collector, PoseStack pose, RenderType type,
                                            SubmitNodeCollector.CustomGeometryRenderer geometry, Operation<Void> draw,
                                            FishingHookRenderState state) {
        var tackle = (TackleHookRenderState) state;
        // The native line connects the rod to the float. The hook below it is part of the sprite.
        if (tackle.hasFloat) draw.call(collector, pose, tackle.hasSinker ? PRIMITIVE_FLOAT_WITH_SINKER : PRIMITIVE_FLOAT, geometry);
    }
}
