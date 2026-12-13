package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.equipment.ArmShield;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Native local prediction also has a separate empty-hand guard before LivingEntity.startUsingItem. */
@Mixin(LocalPlayer.class)
public abstract class ShieldLocalUseMixin {
    @Redirect(method="startUsingItem",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack primitive$virtualHand(LocalPlayer player,InteractionHand hand){return hand==InteractionHand.OFF_HAND&&ArmShield.equipped(player)?ArmShield.get(player):player.getItemInHand(hand);}
}
