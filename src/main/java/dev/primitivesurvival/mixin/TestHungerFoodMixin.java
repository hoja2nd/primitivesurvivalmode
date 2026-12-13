package dev.primitivesurvival.mixin;

import dev.primitivesurvival.TestingRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Allow only opted-in testers to spend food in Peaceful; native exhaustion/saturation still run once. */
@Mixin(FoodData.class)
public abstract class TestHungerFoodMixin {
    @Shadow private float exhaustionLevel;
    @Shadow private float saturationLevel;
    @Shadow private int foodLevel;

    @Inject(method = "tick", at = @At("HEAD"))
    private void primitive$testHunger(ServerPlayer player, CallbackInfo ci) {
        if (TestingRules.naturalHunger(player) && !player.getAbilities().invulnerable
            && player.level().getDifficulty() == Difficulty.PEACEFUL
            && exhaustionLevel > 4.0F && saturationLevel <= 0.0F) {
            foodLevel = Math.max(0, foodLevel - 1);
        }
    }
}
