package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.fire.GlowBerryLights;
import java.util.regex.Pattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor", remap = false)
public abstract class GlowBerryIrisShaderMixin {
    @Unique private static final Pattern PRIMITIVE_BLISS_RANGE = Pattern.compile(
        "(?<prefix>if\\s*\\(blockId\\s*==\\s*BLOCK_CAVE_VINE_BERRIES\\s*\\|\\|\\s*blockId\\s*==\\s*ITEM_GLOW_BERRIES\\)\\s*\\{[^}]*?lightRange\\s*=\\s*)14\\.0\\b");

    @ModifyVariable(method = "glslPreprocessSource", at = @At("HEAD"), argsOnly = true, require = 0)
    private static String primitive$dimRipeBerries(String source) {
        if (source.contains("BLOCK_CAVE_VINE_BERRIES")) {
            source = PRIMITIVE_BLISS_RANGE.matcher(source).replaceAll("${prefix}" + GlowBerryLights.RIPE_LIGHT + ".0");
            // Keep the emitted world light, but avoid making the entire fruiting vine glow like a lamp.
            source = source.replace("if(mc_Entity.x >= 100 && mc_Entity.x < 300) EMISSIVE = 0.5;",
                                    "if(mc_Entity.x >= 100 && mc_Entity.x < 300) EMISSIVE = mc_Entity.x == BLOCK_CAVE_VINE_BERRIES ? 0.025 : 0.5;");
        }
        if (source.contains("// Cave Vines:With Glow Berries")) {
            source = source.replace("vec4(vec3(2.3, 0.9, 0.2) * 3.4, 0.0); // Cave Vines:With Glow Berries",
                                    "vec4(vec3(2.3, 0.9, 0.2) * 1.7, 0.0); // Cave Vines:With Glow Berries");
            source = source.replace("emission = color.r < 0.75 ? 2.5 : 8.0;",
                                    "emission = color.r < 0.75 ? 0.35 : 0.85;");
        }
        return source;
    }
}
