package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.DifficultyCommand;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DifficultyCommand.class)
public abstract class PrimitiveDifficultyCommandMixin {
    @Inject(method="setDifficulty",at=@At("HEAD"),cancellable=true)
    private static void primitive$locked(CommandSourceStack source,Difficulty difficulty,CallbackInfoReturnable<Integer> cir){
        cir.setReturnValue(PrimitiveDifficulty.locked(source));
    }
}
