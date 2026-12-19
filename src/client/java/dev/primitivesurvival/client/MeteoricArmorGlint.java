package dev.primitivesurvival.client;

import java.util.*;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;

/** Native armor shader, mask and scrolling, with the clearer native item foil on etched meteorite armor and bracelet gemstones. */
public final class MeteoricArmorGlint {
    private static final Identifier ETCHED=Identifier.parse("primitive_survival:meteoric_iron_etched");
    private static final Map<Identifier,RenderType> FUSED=new HashMap<>();
    private static final ThreadLocal<Boolean> DRAW=ThreadLocal.withInitial(()->false);
    public static boolean drawing(){return DRAW.get();}
    public static void drawing(boolean value){DRAW.set(value);}
    public static boolean enhancedName(String name){return name.equals("primitive_meteoric_armor_glint")||name.equals("primitive_meteoric_trimmed_armor_glint");}
    public static boolean applies(ResourceKey<EquipmentAsset> asset,ItemStack stack){return asset.identifier().equals(ETCHED)&&MeteoricFinish.etched(stack)&&stack.hasFoil();}
    public static RenderType fused(Identifier texture){return FUSED.computeIfAbsent(texture,key->RenderType.create("primitive_meteoric_armor_glint",RenderSetup.builder(RenderPipelines.ARMOR_CUTOUT_NO_CULL_GLINT)
        .withTexture("Sampler0",key).withTexture("GlintSampler",ItemFeatureRenderer.ENCHANTED_GLINT_ITEM)
        .setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING).useLightmap().useOverlay()
        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).affectsCrumbling().setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup()));}
    private static final RenderType TRIMMED=RenderType.create("primitive_meteoric_trimmed_armor_glint",RenderSetup.builder(RenderPipelines.GLINT)
        .withTexture("Sampler0",ItemFeatureRenderer.ENCHANTED_GLINT_ITEM).setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING)
        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());
    public static RenderType trimmed(){return TRIMMED;}
    private MeteoricArmorGlint(){}
}
