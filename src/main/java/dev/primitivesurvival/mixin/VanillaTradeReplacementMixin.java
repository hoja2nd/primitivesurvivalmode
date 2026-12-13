package dev.primitivesurvival.mixin;
import dev.primitivesurvival.world.VanillaReplacements;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MerchantOffer.class)
public abstract class VanillaTradeReplacementMixin {
    @Shadow @Final @Mutable private ItemCost baseCostA;
    @Shadow @Final @Mutable private Optional<ItemCost> costB;
    @Shadow @Final @Mutable private ItemStack result;
    private static ItemCost cost(ItemCost original){var converted=VanillaReplacements.convert(original.itemStack());return converted.getItem()==original.item().value()?original:new ItemCost(converted.typeHolder(),original.count(),original.components());}
    @Inject(method="<init>",at=@At("RETURN"))
    private void primitive$unifiedTradeItems(CallbackInfo ci){baseCostA=cost(baseCostA);costB=costB.map(VanillaTradeReplacementMixin::cost);result=VanillaReplacements.convert(result);}
}
