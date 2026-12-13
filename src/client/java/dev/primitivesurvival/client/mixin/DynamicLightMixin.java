package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.DynamicTorchLights;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(BlockLightEngine.class)
public abstract class DynamicLightMixin {
    @Inject(method="getEmission",at=@At("RETURN"),cancellable=true)
    private void primitive$heldTorch(long pos,BlockState state,CallbackInfoReturnable<Integer> cir){if(((LightEngineAccessor)(Object)this).primitive$source() instanceof ClientChunkCache)cir.setReturnValue(Math.max(cir.getReturnValue(),DynamicTorchLights.emissionAt(pos)));}
}
