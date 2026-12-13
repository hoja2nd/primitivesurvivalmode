package dev.primitivesurvival.mixin;
import dev.primitivesurvival.mounts.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractChestedHorse.class)
public abstract class MountCargoMixin {
    @Inject(method="getInventoryColumns",at=@At("HEAD"),cancellable=true)
    private void primitive$donkeyCargo(CallbackInfoReturnable<Integer> ci){var h=(AbstractChestedHorse)(Object)this;if(Mounts.supports(h))ci.setReturnValue(Mounts.cargoColumns(h));}
    @Inject(method="mobInteract",at=@At("HEAD"),cancellable=true)
    private void primitive$noChest(net.minecraft.world.entity.player.Player p,net.minecraft.world.InteractionHand hand,CallbackInfoReturnable<net.minecraft.world.InteractionResult> ci){var h=(AbstractChestedHorse)(Object)this;if(Mounts.supports(h)&&p.getItemInHand(hand).is(net.minecraft.world.item.Items.CHEST))ci.setReturnValue(net.minecraft.world.InteractionResult.SUCCESS);}
}
