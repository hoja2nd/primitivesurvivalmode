package dev.primitivesurvival.mixin;

import dev.primitivesurvival.TestingRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keep native Peaceful health healing, but omit free food/saturation for opted-in testers. */
@Mixin(ServerPlayer.class)
public abstract class TestHungerRegenerationMixin {
    @Redirect(method = "tickRegeneration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;needsFood()Z"))
    private boolean primitive$freeFood(FoodData food) {
        return !TestingRules.naturalHunger((ServerPlayer)(Object)this) && food.needsFood();
    }

    @Redirect(method = "tickRegeneration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;setSaturation(F)V"))
    private void primitive$freeSaturation(FoodData food, float saturation) {
        if (!TestingRules.naturalHunger((ServerPlayer)(Object)this)) food.setSaturation(saturation);
    }
}
