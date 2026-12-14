package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.PiglinArchery;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossbowItem.class)
public abstract class PiglinCrossbowMixin {
    @Inject(method="tryLoadProjectiles",at=@At("HEAD"),cancellable=true)
    private static void primitive$load(LivingEntity shooter,ItemStack bow,CallbackInfoReturnable<Boolean> cir) {
        if(shooter instanceof Piglin pig) cir.setReturnValue(PiglinArchery.load(pig,bow));
    }
}
