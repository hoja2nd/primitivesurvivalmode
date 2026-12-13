package dev.primitivesurvival.mixin;

import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AvoidEntityGoal.class)
public interface ScentAvoidGoalAccessor {
    @Accessor("avoidClass") Class<?> primitive$avoidClass();
}
