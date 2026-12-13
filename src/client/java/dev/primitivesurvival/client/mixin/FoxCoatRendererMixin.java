package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.FoxCoatRenderState;
import dev.primitivesurvival.entities.FurVariants;
import net.minecraft.client.renderer.entity.FoxRenderer;
import net.minecraft.client.renderer.entity.state.FoxRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.fox.Fox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FoxRenderer.class)
public abstract class FoxCoatRendererMixin {
    @Inject(method = "createRenderState()Lnet/minecraft/client/renderer/entity/state/FoxRenderState;", at = @At("HEAD"), cancellable = true)
    private void primitive$coatState(CallbackInfoReturnable<FoxRenderState> callback) {
        callback.setReturnValue(new FoxCoatRenderState());
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/fox/Fox;Lnet/minecraft/client/renderer/entity/state/FoxRenderState;F)V", at = @At("RETURN"))
    private void primitive$readCoat(Fox fox, FoxRenderState state, float partial, CallbackInfo callback) {
        if (state instanceof FoxCoatRenderState custom) custom.silver = FurVariants.coat(fox).equals(FurVariants.SILVER_FOX);
    }

    @Inject(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/FoxRenderState;)Lnet/minecraft/resources/Identifier;", at = @At("HEAD"), cancellable = true)
    private void primitive$silverTexture(FoxRenderState state, CallbackInfoReturnable<Identifier> callback) {
        if (state instanceof FoxCoatRenderState custom && custom.silver) {
            String suffix = (state.isBaby ? "_baby" : "") + (state.isSleeping ? "_sleep" : "");
            callback.setReturnValue(Identifier.parse("primitive_survival:textures/entity/silver_fox" + suffix + ".png"));
        }
    }
}
