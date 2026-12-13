package dev.primitivesurvival.mixin;

import dev.primitivesurvival.world.earth.EarthWorld;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.core.Registry;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldDimensions.class)
public abstract class EarthPresetMixin {
    @Inject(method="bake",at=@At("HEAD"))
    private void primitive$earthCircumference(Registry<LevelStem> registry, CallbackInfoReturnable<WorldDimensions.Complete> callback) {
        // NovoAtlas is a generator subclass, so the official API stamps its existing instance.
        // Apply after the creation screen has stripped previous shapes, immediately before baking.
        EarthWorld.withEarthShape((WorldDimensions)(Object)this);
    }
}
