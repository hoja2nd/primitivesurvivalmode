package dev.primitivesurvival.client.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.rendertype.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Authored skins contain only opaque and empty pixels, so they belong in the solid entity pass. */
@Mixin(LivingEntityRenderer.class)
public abstract class AppearanceOpaqueMixin {
    @Inject(method="getRenderType",at=@At("HEAD"),cancellable=true)
    private void primitive$opaqueSkin(LivingEntityRenderState state,boolean visible,boolean forceTransparent,boolean glowing,CallbackInfoReturnable<RenderType> cir){
        if(visible&&!forceTransparent&&state instanceof AvatarRenderState avatar){
            var texture=avatar.skin.body().texturePath();
            if(texture.getNamespace().equals("primitive_survival")&&texture.getPath().startsWith("generated/appearance/"))cir.setReturnValue(RenderTypes.entityCutout(texture));
        }
    }
}
