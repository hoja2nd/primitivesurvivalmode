package dev.primitivesurvival.mixin;
import net.minecraft.world.DifficultyInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(DifficultyInstance.class)
public abstract class LocalDifficultyMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true,ordinal=1)
    private static long primitive$noInhabitedDifficulty(long inhabitedTime){return 0L;}
}
