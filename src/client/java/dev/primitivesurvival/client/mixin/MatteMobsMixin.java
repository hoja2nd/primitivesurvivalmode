package dev.primitivesurvival.client.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor",remap=false)
abstract class MatteMobsMixin {
    @Unique private static final String BLISS_MOB =
        "currentRenderedItemId == 0 && (entityId == 1603 || entityId == 1604 || entityId == 1606 || entityId == 1608"
        +" || entityId == 1801 || entityId == 1802 || entityId == 1803 || entityId == 1830)";
    // Bliss packs floor(alpha * 255) into the same texel as the opaque colour.
    // The low byte (light) remains in the decoded fraction. Floor it before comparing.
    // 116 is inside its entity band (0.45 +/- 0.01), distinct from the default 114.
    @Unique private static final String BLISS_MATTE_MASK = "116.0";
    // 192 is inside the hand band (0.75 +/- 0.01), distinct from the usual 191.
    @Unique private static final String BLISS_LAMP_MASK = "192.0";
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
            var uniforms=(source.contains("uniform int entityId;") ? "" : "\n#ifdef ENTITIES\nuniform int entityId;\n#endif\n")
                +(source.contains("uniform int currentRenderedItemId;") ? "" :
                    "\n#if defined(ENTITIES) || defined(HAND)\nuniform int currentRenderedItemId;\n#endif\n");
            source=source.replace("uniform vec4 entityColor;","uniform vec4 entityColor;"+uniforms);
            if(solid) return source.replace(specular,"""
                #ifdef HAND
                // Suppress the landscape reflection on the opaque bowl, preserving hand lighting.
                if (currentRenderedItemId == 927 && Albedo.a == 0.75) Albedo.a = (%s + 0.5) / 255.0;
                #endif
                """.formatted(BLISS_LAMP_MASK)+specular+"""

                #ifdef ENTITIES
                if (%s) {
                    gl_FragData[1].rg = vec2(0.0);
                    if (Albedo.a > 0.0) Albedo.a = (%s + 0.5) / 255.0;
                }
                #endif
                """.formatted(BLISS_MOB,BLISS_MATTE_MASK));
            // A neutral tangent normal also prevents glass-like distortion through translucent skins.
            String refraction="gl_FragData[2] = vec4(encodeVec2(TangentNormal),";
            return source.replace(refraction,"\n#ifdef ENTITIES\nif ("+BLISS_MOB+") TangentNormal = vec2(0.5);\n#endif\n"+refraction)
                .replace(reflection,"\n#ifdef ENTITIES\nif ("+BLISS_MOB+") f0 = 0.0;\n#endif\n"+reflection);
        }
        // Bliss normally clamps F0 to at least 0.02. A zero pair explicitly skips even grazing reflections.
        String call="DoSpecularReflections(gl_FragData[0].rgb, viewPos, feetPlayerPos_normalized";
        if(source.contains(call) && source.contains("SpecularTex.r, SpecularTex.g")) {
            // The specular texture is filtered independently. Read the tag from the exact colour
            // texel so neighbouring terrain cannot restore reflections on a matte body.
            String mask="float opaqueMasks = dataUnpacked1.w;";
            if(source.contains(mask)) {
                source=source.replace(mask,mask+"\nbool primitiveMatte = floor(opaqueMasks * 255.0 + 0.001) == "+BLISS_MATTE_MASK+";\n");
                // In the Nether the ambient occlusion pass samples terrain depth behind mobs.
                // Keep diffuse normal and block lighting but exclude that projected terrain.
                String ambient="Indirect_lighting = skyCloudsFromTexLOD2(normal, colortex4, 6).rgb / 30.0;";
                source=source.replace(ambient,"if (primitiveMatte) SSAO_SSS.x = 1.0;\n"+ambient)
                    .replace("if(!hand) Indirect_lighting = ApplySSRT(", "if(!hand && !primitiveMatte) Indirect_lighting = ApplySSRT(");
                return source.replace(call,"if (!primitiveMatte && floor(opaqueMasks * 255.0 + 0.001) != "
                    +BLISS_LAMP_MASK+" && SpecularTex.r + SpecularTex.g > 0.001) "+call);
            }
            return source.replace(call,"if (SpecularTex.r + SpecularTex.g > 0.001) "+call);
        }
        // Bliss also refracts the scene with its separate translucent buffers, even when
        // specular reflections are disabled. Keep real glass/water in front of the mob.
        String layer="bool isEntity = abs(translucentMasks - 0.9) < 0.01 || isReflectiveEntity;";
        if(source.contains(layer) && source.contains("ApplyDistortion(refractedCoord")
                && source.contains("float z2 = texture2D(depthtex1,texcoord).x;")
                && source.contains("uniform sampler2D colortex1;")) {
            return source.replace(layer,layer+"""

                float primitiveMask = decodeVec2(texelFetch2D(colortex1, ivec2(gl_FragCoord.xy), 0).a).y;
                if (floor(primitiveMask * 255.0 + 0.001) == %s && (z >= z2 || !isReflective && !isEntity && albedo.a < 0.01)) {
                    tangentNormals = vec2(0.0);
                    albedo.a = 0.0;
                    TranslucentShader = vec4(0.0);
                }
                """.formatted(BLISS_MATTE_MASK));
        }
        String hit="color.rgb = mix(color.rgb, entityColor.rgb, entityColor.a);";
        if(source.contains(hit) && source.contains("float smoothnessG = 0.0, highlightMult")
            && source.contains("Entity Reflection Handling")) {
            return source.replace(hit,"if ("+COMPLEMENTARY_MOB+") { smoothnessD = 0.0; smoothnessG = 0.0;"
                +" highlightMult = 0.0; materialMask = OSIEBCA * 254.0; }\n"+hit);
        }
        return source;
    }
}
