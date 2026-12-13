package dev.primitivesurvival.client.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.IdMap", remap = false)
public abstract class GlowBerryIrisItemMixin {
    @Inject(method = "parseItemIdMap", at = @At("RETURN"), cancellable = true, require = 0)
    private static void primitive$removeBerryLightMaterial(CallbackInfoReturnable<Object2IntMap<?>> ci) {
        var original = ci.getReturnValue();
        var filtered = new Object2IntOpenHashMap<>(original);
        if (filtered.keySet().removeIf(id -> "minecraft:glow_berries".equals(id.toString()))) {
            filtered.defaultReturnValue(original.defaultReturnValue());
            ci.setReturnValue(filtered);
        }
    }
}
