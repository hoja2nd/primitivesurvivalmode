package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.primitivesurvival.dimensions.DimensionStructures;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StructureStart.class)
public abstract class VanillaStructurePiecesMixin {
    @WrapMethod(method="placeInChunk")
    private void primitive$place(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,
                                 BoundingBox bounds,ChunkPos chunk,Operation<Void> original) {
        var start=(StructureStart)(Object)this;
        var key=manager.registryAccess().lookupOrThrow(Registries.STRUCTURE).getResourceKey(start.getStructure()).orElse(null);
        if (key!=null && dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level) && (key==BuiltinStructures.STRONGHOLD || level.getLevel().dimension()!=Level.OVERWORLD)) return;
        if (key!=null && !DimensionStructures.allowed(key,level.getLevel().dimension())) return;
        Runnable placement=()->DimensionStructures.place(key,()->original.call(level,manager,generator,random,bounds,chunk));
        if (key==BuiltinStructures.FORTRESS) {
            dev.primitivesurvival.dimensions.FortressLava.place(start,level,chunk,placement);
            dev.primitivesurvival.dimensions.NetherPopulation.residents(start,level,bounds);
        } else placement.run();
    }
}
