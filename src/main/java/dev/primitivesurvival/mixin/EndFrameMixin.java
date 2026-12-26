package dev.primitivesurvival.mixin;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderEyeItem.class)
public abstract class EndFrameMixin {
    @Inject(method="useOn",at=@At("HEAD"),cancellable=true)
    private void primitive$preserveEye(UseOnContext context,CallbackInfoReturnable<InteractionResult> cir){
        var player=context.getPlayer();
        if((player==null||!player.isCreative())&&context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.END_PORTAL_FRAME))
            cir.setReturnValue(InteractionResult.FAIL);
    }
}
