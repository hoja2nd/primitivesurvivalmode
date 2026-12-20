package dev.primitivesurvival.client;

import java.util.*;
import java.io.IOException;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;

/** Native armor shader, mask and scrolling, with softer foil for etched gear and bracelet stones. */
public final class MeteoricArmorGlint {
    public static final Identifier SOFT_GLINT=Identifier.parse("primitive_survival:dynamic/soft_glint");

    // The vanilla shader squares the sampled RGB before adding it to the base color.
    // Keep the active pack's scrolling pattern, sampler metadata and alpha on every reload.
    public static final class SoftGlintTexture extends SimpleTexture {
        public SoftGlintTexture(){super(ItemFeatureRenderer.ENCHANTED_GLINT_ITEM);}
        @Override public TextureContents loadContents(ResourceManager resources) throws IOException {
            try(var source=super.loadContents(resources)){
                return new TextureContents(source.image().mappedCopy(pixel->ARGB.scaleRGB(pixel,.65f)),source.metadata());
            }
        }
    }

    private static RenderType itemLayer(boolean translucent){
        var setup=RenderSetup.builder(translucent?RenderPipelines.ITEM_TRANSLUCENT_GLINT:RenderPipelines.ITEM_CUTOUT_GLINT);
        if(translucent)setup.setOitPipelines(RenderPipelines.OIT_ITEM_GLINT).sortOnUpload();
        return RenderType.create(translucent?"primitive_meteoric_item_translucent_glint":"primitive_meteoric_item_glint",
            setup.withTexture("Sampler0",TextureAtlas.LOCATION_ITEMS).withTexture("GlintSampler",SOFT_GLINT)
                .setTextureTransform(TextureTransform.GLINT_TEXTURING).useLightmap().useOverlay().affectsCrumbling()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup());
    }
    private static final RenderType ITEM=itemLayer(false), TRANSLUCENT_ITEM=itemLayer(true);
    public static RenderType item(boolean translucent){return translucent?TRANSLUCENT_ITEM:ITEM;}

    private static final Identifier ETCHED=Identifier.parse("primitive_survival:meteoric_iron_etched");
    private static final Map<Identifier,RenderType> FUSED=new HashMap<>();
    private static final ThreadLocal<Boolean> DRAW=ThreadLocal.withInitial(()->false);
    public static boolean drawing(){return DRAW.get();}
    public static void drawing(boolean value){DRAW.set(value);}
    public static boolean enhancedName(String name){return switch(name){
        case "primitive_meteoric_armor_glint","primitive_meteoric_trimmed_armor_glint",
             "primitive_meteoric_item_glint","primitive_meteoric_item_translucent_glint" -> true;
        default -> false;
    };}
    public static boolean applies(ResourceKey<EquipmentAsset> asset,ItemStack stack){return asset.identifier().equals(ETCHED)&&MeteoricFinish.etched(stack)&&stack.hasFoil();}
    public static RenderType fused(Identifier texture){return FUSED.computeIfAbsent(texture,key->RenderType.create("primitive_meteoric_armor_glint",RenderSetup.builder(RenderPipelines.ARMOR_CUTOUT_NO_CULL_GLINT)
        .withTexture("Sampler0",key).withTexture("GlintSampler",SOFT_GLINT)
        .setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING).useLightmap().useOverlay()
        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).affectsCrumbling().setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup()));}
    private static final RenderType TRIMMED=RenderType.create("primitive_meteoric_trimmed_armor_glint",RenderSetup.builder(RenderPipelines.GLINT)
        .withTexture("Sampler0",SOFT_GLINT).setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING)
        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());
    public static RenderType trimmed(){return TRIMMED;}
    private MeteoricArmorGlint(){}
}
