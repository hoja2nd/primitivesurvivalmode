package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.client.MeteoricArmorGlint;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EquipmentLayerRenderer.class)
public abstract class MeteoricArmorGlintMixin {
    @WrapOperation(method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType primitive$etchedFoil(Identifier texture,Operation<RenderType> original,@Local(argsOnly=true)ResourceKey<EquipmentAsset> asset,@Local(argsOnly=true)ItemStack stack){
        return MeteoricArmorGlint.applies(asset,stack)?MeteoricArmorGlint.fused(texture):original.call(texture);
    }
    @WrapOperation(method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/rendertype/RenderTypes;trimmedArmorGlint()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType primitive$etchedTrimFoil(Operation<RenderType> original,@Local(argsOnly=true)ResourceKey<EquipmentAsset> asset,@Local(argsOnly=true)ItemStack stack){
        return MeteoricArmorGlint.applies(asset,stack)?MeteoricArmorGlint.trimmed():original.call();
    }
}
