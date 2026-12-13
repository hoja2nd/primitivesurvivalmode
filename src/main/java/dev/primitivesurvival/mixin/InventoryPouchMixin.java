package dev.primitivesurvival.mixin;

import dev.primitivesurvival.storage.MaterialPouch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class InventoryPouchMixin {
    @Shadow @Final public Player player;

    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void primitive$topUpPouch(ItemStack moving, CallbackInfoReturnable<Boolean> result) {
        if (!(player instanceof ServerPlayer owner) || owner.isSpectator() || moving.isEmpty()) return;
        MaterialPouch.topUp(owner, moving);
        if (moving.isEmpty()) result.setReturnValue(true);
    }
}
