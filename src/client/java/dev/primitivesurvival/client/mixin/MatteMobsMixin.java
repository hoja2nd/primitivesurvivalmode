package dev.primitivesurvival.client.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor",remap=false)
abstract class MatteMobsMixin {
    @Unique private static final String BLISS_MOB =
        "currentRenderedItemId == 0 && (entityId == 1603 || entityId == 1604 || entityId == 1606 || entityId == 1608"
        +" || entityId == 1801 || entityId == 1802 || entityId == 1803 || entityId == 1830)";
    @Unique private static final String COMPLEMENTARY_MOB =
        "currentRenderedItemId == 0 && (entityId == 50012 || (entityId >= 50020 && entityId <= 50068)"
        +" || entityId == 50080 || entityId == 50084 || entityId == 50100 || entityId == 50104"
        +" || entityId == 50108 || entityId == 50116 || entityId == 50120 || entityId == 50124 || entityId == 50252)";

    @ModifyVariable(method="glslPreprocessSource",at=@At("HEAD"),argsOnly=true,require=0)
    private static String primitive$matte(String source) {
        // Preserve lighting, emissive eyes, damage flashes, equipment and the separate item glint pass.
        String specular="gl_FragData[1].rg = SpecularTex.rg;";
        String reflection="if (f0 > 0.0){";
        boolean solid=source.contains(specular) && source.contains("encodeVec2(Albedo.x,data1.x)");
        boolean translucent=source.contains("bool isReflectiveEntity = abs(MATERIALS") && source.contains(reflection);
        if((solid || translucent) && source.contains("uniform vec4 entityColor;")) {
            var uniforms="\n#ifdef ENTITIES\n"
                +(source.contains("uniform int entityId;") ? "" : "uniform int entityId;\n")
                +(source.contains("uniform int currentRenderedItemId;") ? "" : "uniform int currentRenderedItemId;\n")
                +"#endif\n";
            source=source.replace("uniform vec4 entityColor;","uniform vec4 entityColor;"+uniforms);
            if(solid) return source.replace(specular,specular+"\n#ifdef ENTITIES\nif ("+BLISS_MOB+") gl_FragData[1].rg = vec2(0.0);\n#endif\n");
            return source.replace(reflection,"\n#ifdef ENTITIES\nif ("+BLISS_MOB+") f0 = 0.0;\n#endif\n"+reflection);
        }
        // Bliss normally clamps F0 to at least 0.02. A zero pair explicitly skips even grazing reflections.
        String call="DoSpecularReflections(gl_FragData[0].rgb, viewPos, feetPlayerPos_normalized";
        if(source.contains(call) && source.contains("SpecularTex.r, SpecularTex.g"))
            return source.replace(call,"if (SpecularTex.r + SpecularTex.g > 0.001) "+call);
        String hit="color.rgb = mix(color.rgb, entityColor.rgb, entityColor.a);";
        if(source.contains(hit) && source.contains("float smoothnessG = 0.0, highlightMult")
            && source.contains("Entity Reflection Handling")) {
            return source.replace(hit,"if ("+COMPLEMENTARY_MOB+") { smoothnessD = 0.0; smoothnessG = 0.0;"
                +" highlightMult = 0.0; materialMask = OSIEBCA * 254.0; }\n"+hit);
        }
        return source;
    }
}
