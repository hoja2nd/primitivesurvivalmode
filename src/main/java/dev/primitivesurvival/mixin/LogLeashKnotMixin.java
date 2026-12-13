package dev.primitivesurvival.mixin;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LeashFenceKnotEntity.class)
public abstract class LogLeashKnotMixin {
    @Inject(method = "survives", at = @At("HEAD"), cancellable = true)
    private void primitive$allowLogAnchor(CallbackInfoReturnable<Boolean> result) {
        var knot=(LeashFenceKnotEntity)(Object)this;
        if (knot.level().getBlockState(knot.getPos()).is(BlockTags.LOGS)) result.setReturnValue(true);
    }
}
