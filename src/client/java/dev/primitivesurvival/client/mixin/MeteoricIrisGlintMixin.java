package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.MeteoricArmorGlint;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Iris selects its own sampler for fused armor. Reuse the already prepared brighter native texture in this draw only. */
@Pseudo
@Mixin(targets="net.irisshaders.iris.pipeline.programs.ExtendedShader",remap=false)
public abstract class MeteoricIrisGlintMixin {
    @ModifyArg(method="getGlintSamplerFor",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/texture/TextureManager;getTexture(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/AbstractTexture;"),index=0,require=0,remap=false)
    private Identifier primitive$etchedSampler(Identifier original){return MeteoricArmorGlint.drawing()&&original.equals(ItemFeatureRenderer.ENCHANTED_GLINT_ARMOR)?ItemFeatureRenderer.ENCHANTED_GLINT_ITEM:original;}
}
