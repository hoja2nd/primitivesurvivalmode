package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.equipment.FishingTackle;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingRodItem.class)
abstract class FishingRodTackleMixin {
    @ModifyExpressionValue(method = "use", at = @At(value = "NEW", target = "net/minecraft/world/entity/projectile/FishingHook"))
    private FishingHook primitive$castWithTackle(FishingHook hook, Level level, Player player, InteractionHand hand) {
        ((FishingTackle.Cast) hook).primitive$tackle(FishingTackle.on(player.getItemInHand(hand)));
        return hook;
    }
}
