package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.EndIslands;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(TheEndBiomeSource.class)
public abstract class EndBiomeRadiusMixin {
    @ModifyConstant(method="getNoiseBiome",constant=@Constant(longValue=4096L))
    private long primitive$islandRadius(long original) {
        return EndIslands.CENTRAL_RADIUS_SQUARED;
    }
}
