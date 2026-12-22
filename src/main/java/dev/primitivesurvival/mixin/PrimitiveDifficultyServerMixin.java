package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class PrimitiveDifficultyServerMixin {
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$import(CallbackInfo ci){
        var server=(MinecraftServer)(Object)this;
        var data=server.getWorldData();
        PrimitiveDifficulty.importLegacy(data,PrimitiveDifficulty.Choice.of(data.getDifficulty(),server.getGameRules().get(PrimitiveDifficulty.RULE)));
    }
}
