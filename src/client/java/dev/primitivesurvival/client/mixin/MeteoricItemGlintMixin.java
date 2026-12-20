package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.primitivesurvival.client.MeteoricArmorGlint;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Select the ordinary foil layer at bake time, leaving other sprites and non-foil draws alone. */
@Mixin(MaterialInfo.class)
abstract class MeteoricItemGlintMixin {
    @ModifyReturnValue(method="of",at=@At("RETURN"))
    private static MaterialInfo primitive$etchedItem(MaterialInfo material){
        var sprite=material.sprite();
        var id=sprite.contents().name();
        if(!sprite.atlasLocation().equals(TextureAtlas.LOCATION_ITEMS) || !id.getNamespace().equals("primitive_survival")
                || !id.getPath().startsWith("item/meteoric_iron_") || !id.getPath().endsWith("_etched"))return material;
        return new MaterialInfo(sprite,material.layer(),material.itemRenderType(),
            MeteoricArmorGlint.item(material.layer().translucent()),material.itemGlintSpecialRenderType(),
            material.tintIndex(),material.shadeDirectionOverride(),material.lightEmission());
    }
}
