package dev.primitivesurvival.mixin;

import dev.primitivesurvival.tribes.Mercenaries;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class MercenaryGiftMergeMixin {
    @Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
    private void primitive$keepGiftOwnership(ItemEntity other, CallbackInfo ci) {
        ItemEntity drop = (ItemEntity) (Object) this;
        boolean gift = Mercenaries.isGift(drop), otherGift = Mercenaries.isGift(other);
        if (gift != otherGift || gift && (drop.getOwner() == null || drop.getOwner() != other.getOwner())) ci.cancel();
    }
}
