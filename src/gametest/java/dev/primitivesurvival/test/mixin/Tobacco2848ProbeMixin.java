package dev.primitivesurvival.test.mixin;

import dev.primitivesurvival.test.Tobacco2848Probe;
import dev.primitivesurvival.tobacco.TobaccoPlants;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TobaccoPlants.Wild.class)
public final class Tobacco2848ProbeMixin {
    @Inject(method="place",at=@At("RETURN"))
    private void observed(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin,CallbackInfoReturnable<Boolean> result){Tobacco2848Probe.observed(world,origin,result.getReturnValue());}
}
