package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DedicatedServerProperties.class)
public abstract class PrimitiveDifficultyPropertiesMixin {
    @ModifyExpressionValue(method="<init>",at=@At(value="FIELD",target="Lnet/minecraft/world/Difficulty;EASY:Lnet/minecraft/world/Difficulty;"))
    private Difficulty primitive$default(Difficulty original){return Difficulty.NORMAL;}
}
