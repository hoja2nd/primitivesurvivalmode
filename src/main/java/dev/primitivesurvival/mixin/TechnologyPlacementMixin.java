package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.EraTechnology;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class TechnologyPlacementMixin {
    // Both hands reach this point after ordinary block interactions and before placement or payment.
    @Inject(method="place",at=@At("HEAD"),cancellable=true)
    private void primitive$technology(BlockPlaceContext context,CallbackInfoReturnable<InteractionResult> result) {
        var player=context.getPlayer();
        if(player!=null && !player.isCreative() && !player.isSpectator()
                && EraTechnology.restricted(((BlockItem)(Object)this).getBlock()))
            result.setReturnValue(InteractionResult.FAIL);
    }
}
