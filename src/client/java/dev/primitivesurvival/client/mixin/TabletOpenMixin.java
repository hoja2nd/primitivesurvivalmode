package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.TabletScreens;
import dev.primitivesurvival.records.ClayTablets;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LocalPlayer.class)
public abstract class TabletOpenMixin {
    @Inject(method="openItemGui",at=@At("HEAD"),cancellable=true)
    private void primitive$clayGui(ItemStack stack,InteractionHand hand,CallbackInfo ci){if(ClayTablets.is(stack)){TabletScreens.open((LocalPlayer)(Object)this,stack,hand);ci.cancel();}}
}
