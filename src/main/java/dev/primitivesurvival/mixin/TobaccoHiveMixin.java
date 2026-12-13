package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tobacco.Tobacco;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(CampfireBlock.class)
public abstract class TobaccoHiveMixin {
    @Inject(method="isSmokeyPos",at=@At("RETURN"),cancellable=true)
    private static void primitive$tobaccoCalmsHive(Level level,BlockPos pos,CallbackInfoReturnable<Boolean> cir){if(!cir.getReturnValue()&&Tobacco.smoked(level,pos))cir.setReturnValue(true);}
}
