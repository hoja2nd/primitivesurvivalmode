package dev.primitivesurvival.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.placement.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reject the selected subfeature, retaining the ordinary trees in mixed forest selectors. */
@Mixin(FeaturePlacer.class)
public abstract class NaturalVegetationMixin {
    @Shadow @Final private WorldGenLevel level;
    @Inject(method="place(Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Z)Z",at=@At("HEAD"),cancellable=true)
    private void primitive$ordinaryForests(PlacedFeature placed,RandomSource random,BlockPos origin,boolean biomeCheck,CallbackInfoReturnable<Boolean> cir){
        if(!(level instanceof WorldGenRegion))return;
        boolean paleOak=placed.feature().unwrapKey().map(key->key.identifier().getNamespace().equals("minecraft")&&key.identifier().getPath().startsWith("pale_oak")).orElse(false);
        if(paleOak||placed.feature().value() instanceof AbstractHugeMushroomFeature)cir.setReturnValue(false);
    }
}
