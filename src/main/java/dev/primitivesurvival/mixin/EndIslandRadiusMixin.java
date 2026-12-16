package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.EndIslands;
import net.minecraft.world.level.levelgen.densityfunction.generator.EndIslandFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(EndIslandFunction.class)
public abstract class EndIslandRadiusMixin {
    @ModifyConstant(method="getHeightValue",constant=@Constant(longValue=4096L))
    private static long primitive$islandRadius(long original) {
        return EndIslands.CENTRAL_RADIUS_SQUARED;
    }
}
