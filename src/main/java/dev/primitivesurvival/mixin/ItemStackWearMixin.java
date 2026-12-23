package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.equipment.MetalBalance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public abstract class ItemStackWearMixin {
    @ModifyExpressionValue(method="<clinit>",at=@At(value="INVOKE",target="Lcom/mojang/serialization/MapCodec;recursive(Ljava/lang/String;Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<ItemStack> primitive$wear(MapCodec<ItemStack> original){
        return MetalBalance.stacks(original);
    }
}
