package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.DimensionStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndCityPieces.EndCityPiece.class)
public abstract class EndCityResidentMixin {
    @Inject(method="handleDataMarker",at=@At("HEAD"),cancellable=true)
    private void primitive$residents(String marker,BlockPos pos,ServerLevelAccessor level,RandomSource random,BoundingBox bounds,CallbackInfo ci) {
        if (!marker.startsWith("Sentry") && !marker.startsWith("Elytra")) return;
        if (bounds.isInside(pos)) DimensionStructures.settle(level,bounds,pos,true);
        ci.cancel(); // Suppress the vanilla shulker or the entire framed elytra.
    }
}
