package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import java.util.function.Consumer;
import net.minecraft.core.component.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Large pots use a plain pottery surface; native four-brick decoration names are misleading. */
@Mixin(ItemStack.class)
public abstract class LargePotTooltipMixin {
    @WrapWithCondition(method="addDetailsToTooltip",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V"))
    private boolean primitive$plainPot(ItemStack stack,DataComponentType<?> type,Item.TooltipContext context,TooltipDisplay display,Consumer<Component> lines,TooltipFlag flag){
        return !stack.is(Items.DECORATED_POT)||type!=DataComponents.POT_DECORATIONS;
    }
}
