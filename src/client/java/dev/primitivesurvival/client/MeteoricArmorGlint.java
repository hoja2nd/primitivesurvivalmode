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

/** Native armor shader, mask and scrolling, with separate foil intensities for worn gear and loose gems. */
public final class MeteoricArmorGlint {
    public static final Identifier SOFT_GLINT=Identifier.parse("primitive_survival:dynamic/soft_glint");

    public static final Identifier GEM_GLINT=Identifier.parse("primitive_survival:dynamic/gem_glint");

    // The vanilla shader squares the sampled RGB before adding it to the base color.
    // Keep the active pack's scrolling pattern, sampler metadata and alpha on every reload.
    public static final class SoftGlintTexture extends SimpleTexture {
        private final float scale;
        public SoftGlintTexture(float scale){
            super(ItemFeatureRenderer.ENCHANTED_GLINT_ITEM);
            this.scale=scale;
        }
        @Override public TextureContents loadContents(ResourceManager resources) throws IOException {
            try(var source=super.loadContents(resources)){
                return new TextureContents(source.image().mappedCopy(pixel->ARGB.scaleRGB(pixel,scale)),source.metadata());
            }
        }
    }

    private static RenderType itemLayer(String name,Identifier glint,boolean translucent){
        var setup=RenderSetup.builder(translucent?RenderPipelines.ITEM_TRANSLUCENT_GLINT:RenderPipelines.ITEM_CUTOUT_GLINT);
        if(translucent)setup.setOitPipelines(RenderPipelines.OIT_ITEM_GLINT).sortOnUpload();
        return RenderType.create(name,setup.withTexture("Sampler0",TextureAtlas.LOCATION_ITEMS)
            .withTexture("GlintSampler",glint).setTextureTransform(TextureTransform.GLINT_TEXTURING)
            .useLightmap().useOverlay().affectsCrumbling().setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup());
    }
    private static final RenderType ITEM=itemLayer("primitive_meteoric_item_glint",SOFT_GLINT,false);
    private static final RenderType TRANSLUCENT_ITEM=itemLayer("primitive_meteoric_item_translucent_glint",SOFT_GLINT,true);
    private static final RenderType GEM=itemLayer("primitive_gem_item_glint",GEM_GLINT,false);
    private static final RenderType TRANSLUCENT_GEM=itemLayer("primitive_gem_item_translucent_glint",GEM_GLINT,true);
    public static RenderType item(boolean translucent){return translucent?TRANSLUCENT_ITEM:ITEM;}
    public static RenderType gem(boolean translucent){return translucent?TRANSLUCENT_GEM:GEM;}

    private static final Identifier ETCHED=Identifier.parse("primitive_survival:meteoric_iron_etched");
    private static final Map<Identifier,RenderType> FUSED=new HashMap<>();
    private static final ThreadLocal<Identifier> DRAW=new ThreadLocal<>();
    public static Identifier drawing(){return DRAW.get();}
    public static void drawing(Identifier sampler){
        if(sampler==null)DRAW.remove();
        else DRAW.set(sampler);
    }
    public static Identifier samplerFor(String name){
        return switch(name){
            case "primitive_meteoric_armor_glint","primitive_meteoric_trimmed_armor_glint",
                 "primitive_meteoric_item_glint","primitive_meteoric_item_translucent_glint" -> SOFT_GLINT;
            case "primitive_gem_item_glint","primitive_gem_item_translucent_glint" -> GEM_GLINT;
            default -> null;
        };
    }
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
