package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.world.QuartzGeodes;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quartz crystals use their amethyst counterparts' shader material by default. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.materialmap.BlockMaterialMapping", remap = false)
public abstract class QuartzIrisMaterialMixin {
    @Inject(method = "createBlockStateIdMap", at = @At("RETURN"), require = 0)
    private static void primitive$inheritCrystalMaterials(CallbackInfoReturnable<Object2IntMap<BlockState>> ci) {
        var ids = ci.getReturnValue();
        QuartzGeodes.forEachAmethystBlock(amethyst -> {
            for (var state : amethyst.getStateDefinition().getPossibleStates()) {
                if (ids.containsKey(state)) ids.putIfAbsent(QuartzGeodes.material(state), ids.getInt(state));
            }
        });
    }
}
