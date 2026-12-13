package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Reuse precisely the native Peaceful despawn predicate, including its species exceptions. */
@Mixin(Mob.class)
public abstract class PrimitiveDifficultyMobMixin {
    @ModifyExpressionValue(method="checkDespawn",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getDifficulty()Lnet/minecraft/world/Difficulty;"))
    private Difficulty primitive$despawn(Difficulty original){return ((Mob)(Object)this).level() instanceof ServerLevel level&&PrimitiveDifficulty.active(level)&&!dev.primitivesurvival.dimensions.DimensionRules.allowed(level,((Mob)(Object)this).getType())?Difficulty.PEACEFUL:original;}
}
