package dev.primitivesurvival.mixin;
import net.minecraft.world.level.chunk.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Camps are ordinary mod features and continue to generate. Terrain/carvers are untouched. */
@Mixin(ChunkGenerator.class)
public abstract class VanillaStructuresMixin {
    @Inject(method="findNearestMapStructure",at=@At("HEAD"),cancellable=true)
    private void primitive$skipRuins(net.minecraft.server.level.ServerLevel level,
            net.minecraft.core.HolderSet<net.minecraft.world.level.levelgen.structure.Structure> targets,
            net.minecraft.core.BlockPos pos,int radius,boolean reference,CallbackInfoReturnable<?> cir){
        if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level) && targets.stream().allMatch(s->s.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.STRONGHOLD)))
            cir.setReturnValue(null);
    }

    @Inject(method="createStructures",at=@At("RETURN"))
    private void primitive$centralCity(RegistryAccess registries,ChunkGeneratorStructureState state,StructureManager manager,
            ChunkAccess chunk,StructureTemplateManager templates,ResourceKey<Level> level,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if(level==Level.END && !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(((StructureWorldAccess)manager).primitive$level()) && chunk.getPos().equals(dev.primitivesurvival.dimensions.EndIslands.CITY))
            dev.primitivesurvival.dimensions.EndIslands.startCity((ChunkGenerator)(Object)this,registries,state,chunk,templates);
    }

    @Inject(method="tryGenerateStructure",at=@At("HEAD"),cancellable=true)
    private void primitive$noVanillaStructureStarts(StructureSet.StructureSelectionEntry selected,StructureManager manager,RegistryAccess registries,RandomState random,StructureTemplateManager templates,long seed,ChunkAccess chunk,ChunkPos source,ResourceKey<Level> level,Climate.Sampler climate,CallbackInfoReturnable<Boolean> cir){
        if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(((StructureWorldAccess)manager).primitive$level()) && selected.structure().is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.STRONGHOLD)){cir.setReturnValue(false);return;}
        if(selected.structure().unwrapKey().map(key->!dev.primitivesurvival.dimensions.DimensionStructures.allowed(key,level)).orElse(false))cir.setReturnValue(false);
    }
}
