package dev.primitivesurvival.test.mixin;

import dev.primitivesurvival.client.MeteoricArmorGlint;
import dev.primitivesurvival.test.MeteoricGlintClientTest;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Test-only before/after selection: never packaged in the production mod. */
@Mixin(MeteoricArmorGlint.class)
public abstract class MeteoricGlintComparisonMixin {
    @Inject(method="samplerFor",at=@At("RETURN"))
    private static void primitive$softItem(String name,CallbackInfoReturnable<Identifier> ci){
        if(ci.getReturnValue()==MeteoricArmorGlint.SOFT_GLINT && name.startsWith("primitive_meteoric_item_"))MeteoricGlintClientTest.itemDraws++;
        if(ci.getReturnValue()==MeteoricArmorGlint.GEM_GLINT)MeteoricGlintClientTest.gemDraws++;
    }
    @Inject(method="fused",at=@At("HEAD"),cancellable=true)
    private static void primitive$nativeComparison(Identifier texture,CallbackInfoReturnable<RenderType> ci){
        if(texture.getPath().endsWith("/bracelet_inlay.png")){
            MeteoricGlintClientTest.inlayDraws++;
            return;
        }
        if(MeteoricGlintClientTest.nativeComparison){MeteoricGlintClientTest.nativeCalls++;ci.setReturnValue(RenderTypes.armorCutoutNoCullGlint(texture));}else MeteoricGlintClientTest.enhancedCalls++;
    }
    @Inject(method="trimmed",at=@At("HEAD"),cancellable=true)
    private static void primitive$nativeTrim(CallbackInfoReturnable<RenderType> ci){
        if(MeteoricGlintClientTest.nativeComparison)ci.setReturnValue(RenderTypes.trimmedArmorGlint());else MeteoricGlintClientTest.trimCalls++;
    }
}
