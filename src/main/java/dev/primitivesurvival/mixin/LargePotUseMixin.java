package dev.primitivesurvival.mixin;
import dev.primitivesurvival.storage.LargePots;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(DecoratedPotBlock.class)
public abstract class LargePotUseMixin {
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="playerWillDestroy",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean primitive$recoverStoragePot(boolean breaksPot){return false;}
    @Inject(method="onProjectileHit",at=@At("HEAD"),cancellable=true)
    private void primitive$keepStorageIntact(Level world,BlockState state,BlockHitResult hit,net.minecraft.world.entity.projectile.Projectile projectile,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){ci.cancel();}
    @Inject(method="useItemOn",at=@At("HEAD"),cancellable=true)
    private void primitive$openWithItem(ItemStack stack,BlockState state,Level world,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> ci){ci.setReturnValue(LargePots.open(world,pos,player));}
    @Inject(method="useWithoutItem",at=@At("HEAD"),cancellable=true)
    private void primitive$openEmpty(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> ci){ci.setReturnValue(LargePots.open(world,pos,player));}
}
