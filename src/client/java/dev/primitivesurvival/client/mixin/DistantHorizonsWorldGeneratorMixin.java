package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.PrimitiveSurvival;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** DH's rough preview is safe only for the exact native noise generator, never an image/custom one. */
@Pseudo
@Mixin(targets="com.seibel.distanthorizons.core.generation.DhWorldGenerator",remap=false)
public abstract class DistantHorizonsWorldGeneratorMixin {
    @Unique private boolean primitive$exactChunks;
    @Shadow private static boolean chunkGenAllowedForDetailLevel(byte detail){throw new AssertionError();}

    @Inject(method="<init>",at=@At("RETURN"),remap=false)
    private void primitive$checkGenerator(CallbackInfo ci){
        try {
            var wrapper=getClass().getField("serverLevelWrapper").get(this);
            var wrapped=wrapper.getClass().getMethod("getWrappedMcObject").invoke(wrapper);
            primitive$exactChunks=!(wrapped instanceof ServerLevel level)
                    ||level.getChunkSource().getGenerator().getClass()!=NoiseBasedChunkGenerator.class;
        } catch(ReflectiveOperationException error){
            primitive$exactChunks=true;
            PrimitiveSurvival.LOGGER.warn("DH preview generator could not be identified; using actual chunks",error);
        }
        if(primitive$exactChunks)PrimitiveSurvival.LOGGER.info("PRIMITIVE_DH_EXACT_GENERATOR: custom/image terrain uses actual chunks only");
    }

    @Inject(method="getLargestDataDetailLevel",at=@At("HEAD"),cancellable=true,remap=false)
    private void primitive$keepCustomHeights(CallbackInfoReturnable<Byte> cir){
        if(primitive$exactChunks)cir.setReturnValue((byte)0);
    }

    @Redirect(method="generateLod",at=@At(value="INVOKE",target="Lcom/seibel/distanthorizons/core/generation/DhWorldGenerator;chunkGenAllowedForDetailLevel(B)Z"),remap=false)
    private boolean primitive$actualCustomChunks(byte detail){
        return primitive$exactChunks?detail==0:chunkGenAllowedForDetailLevel(detail);
    }
}
