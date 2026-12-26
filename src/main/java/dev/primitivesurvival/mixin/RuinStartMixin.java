package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.EndRuin;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only new starts. The native ring placement, biome test, locate target and saved starts stay intact. */
@Mixin(StrongholdStructure.class)
public abstract class RuinStartMixin {
    @Inject(method="generatePieces",at=@At("HEAD"),cancellable=true)
    private static void primitive$ruin(StructurePiecesBuilder pieces,Structure.GenerationContext context,CallbackInfo ci){
        EndRuin.generate(pieces,context);
        ci.cancel();
    }
}
