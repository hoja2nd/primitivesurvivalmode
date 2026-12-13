package dev.primitivesurvival.mixin;
import dev.primitivesurvival.equipment.ArmShield;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(BlockItem.class)
public abstract class ShieldPlacementMixin {
    @Inject(method="place",at=@At("HEAD"),cancellable=true)
    private void primitive$blockInstallation(BlockPlaceContext context,CallbackInfoReturnable<InteractionResult> cir){if(context.getPlayer()!=null&&ArmShield.equipped(context.getPlayer()))cir.setReturnValue(InteractionResult.FAIL);}
}
