package dev.primitivesurvival.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use the ordinary item-consumption path; sneaking preserves Native's projectile use. */
@Mixin(EggItem.class)
public abstract class EdibleEggMixin {
    @Inject(method="use",at=@At("HEAD"),cancellable=true)
    private void primitive$edible(Level level,Player player,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci){
        if(player.isShiftKeyDown())return;var stack=player.getItemInHand(hand);var food=stack.get(DataComponents.CONSUMABLE);
        if(food!=null)ci.setReturnValue(food.startConsuming(player,stack,hand));
    }
}
