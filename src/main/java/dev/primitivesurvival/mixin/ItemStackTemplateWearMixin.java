package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.equipment.MetalBalance;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStackTemplate.class)
public abstract class ItemStackTemplateWearMixin {
    @ModifyExpressionValue(method="<clinit>",at=@At(value="INVOKE",target="Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<ItemStackTemplate> primitive$wear(MapCodec<ItemStackTemplate> original){
        return MetalBalance.templates(original);
    }
}
