package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.tribes.Mercenaries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
abstract class MercenaryDropKeyMixin {
    @ModifyExpressionValue(method = "drop(Z)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity primitive$offerToMercenary(ItemEntity dropped) {
        if (dropped != null) Mercenaries.offerDrop((ServerPlayer) (Object) this, dropped);
        return dropped;
    }
}
