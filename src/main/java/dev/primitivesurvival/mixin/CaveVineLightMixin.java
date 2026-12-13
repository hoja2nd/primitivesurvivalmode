package dev.primitivesurvival.mixin;

import dev.primitivesurvival.fire.GlowBerryLights;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Blocks.class)
public abstract class CaveVineLightMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/CaveVines;emission(I)Ljava/util/function/ToIntFunction;"),
        index = 0, require = 2)
    private static int primitive$ripeBerryLight(int original) {
        return GlowBerryLights.RIPE_LIGHT;
    }
}
