package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.DifficultyCommand;
import net.minecraft.world.Difficulty;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DifficultyCommand.class)
public abstract class PrimitiveDifficultyCommandMixin {
    @Inject(method="setDifficulty",at=@At("HEAD"),cancellable=true)
    private static void primitive$ordinaryNormal(CommandSourceStack source,Difficulty difficulty,CallbackInfoReturnable<Integer> cir){
        if(difficulty==Difficulty.NORMAL&&PrimitiveDifficulty.choice(source.getServer())==PrimitiveDifficulty.Choice.PRIMITIVE){
            if(PrimitiveDifficulty.set(source.getServer(),PrimitiveDifficulty.Choice.NORMAL)){source.sendSuccess(()->Component.translatable("commands.difficulty.success",difficulty.getDisplayName()),true);cir.setReturnValue(1);}
        }
    }
}
