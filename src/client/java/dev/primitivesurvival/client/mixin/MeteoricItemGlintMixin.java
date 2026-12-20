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
    private static MaterialInfo primitive$softFoil(MaterialInfo material){
        var sprite=material.sprite();
        var id=sprite.contents().name();
        if(!sprite.atlasLocation().equals(TextureAtlas.LOCATION_ITEMS))return material;
        boolean gem=switch(id.getNamespace()){
            case "minecraft" -> switch(id.getPath()){
                case "item/diamond","item/emerald","item/amethyst_shard","item/quartz" -> true;
                default -> false;
            };
            case "primitive_survival" -> switch(id.getPath()){
                case "item/rough_opal","item/opal","item/rough_ruby","item/ruby","item/rough_sapphire","item/sapphire" -> true;
                default -> false;
            };
            default -> false;
        };
        boolean etched=id.getNamespace().equals("primitive_survival")
            && id.getPath().startsWith("item/meteoric_iron_") && id.getPath().endsWith("_etched");
        if(!gem && !etched)return material;
        boolean translucent=material.layer().translucent();
        return new MaterialInfo(sprite,material.layer(),material.itemRenderType(),
            gem?MeteoricArmorGlint.gem(translucent):MeteoricArmorGlint.item(translucent),material.itemGlintSpecialRenderType(),
            material.tintIndex(),material.shadeDirectionOverride(),material.lightEmission());
    }
}
