package dev.primitivesurvival.mixin;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(StructureStart.class)
public abstract class VanillaStructurePiecesMixin {
    @Shadow public abstract Structure getStructure();
    @Inject(method="placeInChunk",at=@At("HEAD"),cancellable=true)
    private void primitive$noOldStructureSpillover(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox box,ChunkPos chunk,CallbackInfo ci){
        var key=level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(getStructure());
        if(key!=null&&key.getNamespace().equals("minecraft"))ci.cancel();
    }
}
