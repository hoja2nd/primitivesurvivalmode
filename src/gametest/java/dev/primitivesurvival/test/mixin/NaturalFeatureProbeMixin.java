package dev.primitivesurvival.test.mixin;

import dev.primitivesurvival.test.NaturalFeatureAudit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.placement.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlacedFeature.class)
public abstract class NaturalFeatureProbeMixin {
    @Inject(method="place",at=@At("HEAD"))
    private void primitive$observe(WorldGenLevel level,net.minecraft.world.level.chunk.ChunkGenerator generator,RandomSource random,BlockPos pos,CallbackInfoReturnable<Boolean> cir){
        var placed=(PlacedFeature)(Object)this;
        if(level instanceof WorldGenRegion&&placed.feature().value() instanceof AbstractHugeMushroomFeature)NaturalFeatureAudit.HUGE_ATTEMPTS.incrementAndGet();
    }
}
