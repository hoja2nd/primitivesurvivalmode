package dev.primitivesurvival.mixin;

import dev.primitivesurvival.world.earth.EarthWorld;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class EarthSpawnMixin {
    @Inject(method="getOrigin",at=@At("HEAD"),cancellable=true)
    private void primitive$landSpawn(RandomState state,CallbackInfoReturnable<ChunkPos> callback) {
        var map=EarthWorld.projection((NoiseBasedChunkGenerator)(Object)this);
        if(map==null)return;
        var origin=map.toWorld(127.5,37.0);
        callback.setReturnValue(new ChunkPos((int)Math.floor(origin.x())>>4,(int)Math.floor(origin.z())>>4));
    }
}
