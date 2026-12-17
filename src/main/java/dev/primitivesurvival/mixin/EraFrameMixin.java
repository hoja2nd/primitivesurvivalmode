package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PortalShape.class)
public abstract class EraFrameMixin {
    @Inject(method="createPortalBlocks",at=@At("HEAD"),cancellable=true)
    private void primitive$denyFrame(LevelAccessor level,CallbackInfo ci){
        if(PrimitiveDifficulty.realistic(level))ci.cancel();
    }
}
