package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.ScentMasking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Covers native animal targeting, avoidance and brain sensors, including unprofiled species. */
@Mixin(TargetingConditions.class)
public abstract class ScentTargetingMixin {
    @Redirect(method="test",at=@At(value="INVOKE",target="Ljava/lang/Math;max(DD)D"))
    private double primitive$scentRange(double range,double minimum,ServerLevel level,LivingEntity observer,LivingEntity target){
        return Math.max(range,minimum)*ScentMasking.nativeMultiplier(observer,target);
    }
}
