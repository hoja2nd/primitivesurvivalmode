package dev.primitivesurvival.mixin;
import dev.primitivesurvival.fire.Campfires;
import dev.primitivesurvival.food.Stews;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(CampfireBlock.class)
public abstract class CampfireIgnitionMixin {
    @Inject(method="useItemOn",at=@At("HEAD"),cancellable=true)
    private void primitive$light(ItemStack source,BlockState state,Level w,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> cir){
        var result=Campfires.ignite(source,state,w,pos,player);
        if(result.consumesAction())cir.setReturnValue(result);
        else if(source.is(Stews.STEW)&&!Stews.isRaw(source))cir.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
    }
}
