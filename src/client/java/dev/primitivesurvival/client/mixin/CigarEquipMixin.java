package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.tobacco.Cigars;
import java.util.Objects;
import net.minecraft.client.player.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** A shorter model is still the same active cigar, so it must not trigger native re-equipping. */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class CigarEquipMixin {
    @Inject(method="shouldInstantlyReplaceVisibleItem",at=@At("HEAD"),cancellable=true)
    private void sameActiveCigar(ItemStack visible,ItemStack expected,LocalPlayer player,CallbackInfoReturnable<Boolean> ci){
        if(Cigars.is(visible)&&Cigars.is(expected)&&visible.getCount()==expected.getCount()&&visible.has(Cigars.TOKEN)&&Objects.equals(visible.get(Cigars.TOKEN),expected.get(Cigars.TOKEN))&&ItemStack.matchesIgnoringComponents(visible,expected,t->t.ignoreSwapAnimation()||t==DataComponents.ITEM_MODEL))ci.setReturnValue(true);
    }
}
