package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class PrimitiveDifficultyServerMixin {
    @Inject(method="setDifficulty",at=@At("TAIL"))
    private void primitive$nativeChoice(Difficulty difficulty,boolean force,CallbackInfo ci){PrimitiveDifficulty.nativeChanged((MinecraftServer)(Object)this);}
}
