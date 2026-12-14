package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.PiglinCitadel;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JigsawStructure.class)
public abstract class CitadelStartMixin {
    @Inject(method="findGenerationPoint",at=@At("HEAD"),cancellable=true)
    private void primitive$citadel(Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        var registry=context.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        if (registry.getValue(BuiltinStructures.BASTION_REMNANT)==(Object)this)
            cir.setReturnValue(Optional.of(PiglinCitadel.start(context)));
    }
}
