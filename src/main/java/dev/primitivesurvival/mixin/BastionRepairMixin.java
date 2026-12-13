package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.DimensionStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keep the template's masonry when the decay rule would punch a hole. Leave gilding and other rules alone. */
@Mixin(RuleProcessor.class)
public abstract class BastionRepairMixin {
    @Inject(method="processBlock",at=@At("RETURN"),cancellable=true)
    private void primitive$intact(LevelReader level,BlockPos target,BlockPos reference,BlockPos relative,
                                  StructureBlockInfo input,StructurePlaceSettings settings,CallbackInfoReturnable<StructureBlockInfo> cir) {
        var output=cir.getReturnValue();
        if (output!=null && output.state().isAir() && !input.state().isAir() && DimensionStructures.inBastion())
            cir.setReturnValue(input);
    }
}
