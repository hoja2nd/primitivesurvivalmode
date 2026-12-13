package dev.primitivesurvival.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor", remap = false)
abstract class BlissItemFoilMixin {
    @ModifyVariable(method = "glslPreprocessSource", at = @At("HEAD"), argsOnly = true, require = 0)
    private static String primitive$sampleFusedFoil(String source) {
        // Bliss's separate armor-glint pass never receives 26.3's fused item foil draws.
        if (source.contains("mc_sampleGlint(")) return source;
        if (source.contains("encodeVec2(Albedo.x,data1.x)") && source.contains("VanillaAO")) {
            String writeAlbedo = "gl_FragData[0] = vec4(encodeVec2(Albedo.x,data1.x)";
            return source.replace(writeAlbedo, """
                #if (defined HAND || defined ENTITIES) && !defined DISABLE_ENCHANT_GLINT
                if (mc_hasGlint()) {
                    vec3 foil = mc_sampleGlint();
                    Albedo.rgb = clamp(Albedo.rgb + foil, 0.0, 1.0);
                    gl_FragData[1].a = max(gl_FragData[1].a, dot(foil, vec3(0.333333)));
                }
                #endif
                """ + writeAlbedo);
        }
        String emission = "Emission(gl_FragData[0].rgb, Albedo, SpecularTex.b, exposure);";
        String beforeDepth = "#if defined DISTANT_HORIZONS && defined DH_OVERDRAW_PREVENTION && !defined HAND";
        if (source.contains(emission) && source.contains("FinalColor*0.1")) {
            return source.replace(beforeDepth, """
                #if (defined HAND || defined ENTITIES) && !defined DISABLE_ENCHANT_GLINT
                if (mc_hasGlint()) gl_FragData[0].rgb += mc_sampleGlint() * 0.1;
                #endif
                """ + beforeDepth);
        }
        return source;
    }
}
