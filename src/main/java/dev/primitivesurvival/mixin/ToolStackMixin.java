package dev.primitivesurvival.mixin;

import dev.primitivesurvival.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemStack.class)
public abstract class ToolStackMixin {
    @Inject(method="finishUsingItem",at=@At("RETURN"))
    private void primitive$confirmFinishedUse(net.minecraft.world.level.Level level,net.minecraft.world.entity.LivingEntity user,CallbackInfoReturnable<ItemStack> ci){if(user instanceof ServerPlayer p)EmberCopies.changed(p.containerMenu,p);}
    @Inject(method="isCorrectToolForDrops",at=@At("HEAD"),cancellable=true)
    private void primitive$stoneFracture(net.minecraft.world.level.block.state.BlockState state,CallbackInfoReturnable<Boolean> ci){
        if(((ItemStack)(Object)this).is(ModItems.STONE_HAMMER)&&MiningRules.stoneAllowed(state))ci.setReturnValue(true);
    }
    @Inject(method="getDestroySpeed",at=@At("HEAD"),cancellable=true)
    private void primitive$stoneFractureSpeed(net.minecraft.world.level.block.state.BlockState state,CallbackInfoReturnable<Float> ci){
        if(((ItemStack)(Object)this).is(ModItems.STONE_HAMMER)){
            var speed=MiningRules.stoneSpeed(state);if(speed!=null)ci.setReturnValue(speed);
        }
    }
    @Inject(method="mineBlock",at=@At("HEAD"),cancellable=true)
    private void primitive$obsidianChopping(net.minecraft.world.level.Level level,net.minecraft.world.level.block.state.BlockState state,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,CallbackInfo ci) {
        var stack=(ItemStack)(Object)this;
        if(!stack.is(ModItems.OBSIDIAN_AXE)||!state.is(net.minecraft.tags.BlockTags.LOGS))return;
        if(level instanceof net.minecraft.server.level.ServerLevel server && player instanceof ServerPlayer owner && !player.hasInfiniteMaterials())
            stack.hurtAndBreak((stack.getMaxDamage()+1)/2,server,owner,broken->player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY));
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(ModItems.OBSIDIAN_AXE));ci.cancel();
    }
    @Unique private int primitive$oldCount;
    @Unique private boolean primitive$wasTool;
    @Inject(method = "applyDamage", at = @At("HEAD"))
    private void primitive$rememberBreak(int damage, ServerPlayer player, java.util.function.Consumer<ItemStack> onBreak, CallbackInfo ci) {
        var stack = (ItemStack)(Object)this;
        primitive$oldCount = stack.getCount();
        primitive$wasTool = ToolWear.leavesKindling(stack);
    }
    @Inject(method = "applyDamage", at = @At("RETURN"))
    private void primitive$brokenFuel(int damage, ServerPlayer player, java.util.function.Consumer<ItemStack> onBreak, CallbackInfo ci) {
        var stack = (ItemStack)(Object)this;
        if (player != null && stack.getCount() < primitive$oldCount && primitive$wasTool) {
            var fuel = new ItemStack(ModItems.KINDLING);
            if(!player.getInventory().add(fuel)) player.drop(fuel, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }
    @Inject(method = "split", at = @At("RETURN"))
    private void primitive$oneActiveStone(int count, CallbackInfoReturnable<ItemStack> cir) {
        var original = (ItemStack)(Object)this;
        if(original.getItem() instanceof dev.primitivesurvival.tobacco.Tobacco.Pipe&&!cir.getReturnValue().isEmpty()&&!original.isEmpty()&&dev.primitivesurvival.tobacco.Cigars.active(original))dev.primitivesurvival.tobacco.Cigars.fresh(original);
        if (!cir.getReturnValue().isEmpty() && ToolWear.stone(original) && !original.isEmpty()) ToolWear.set(original, 0);
        if (!cir.getReturnValue().isEmpty() && original.getItem() instanceof dev.primitivesurvival.metallurgy.MeteoricFinish.WhetstoneItem && !original.isEmpty()) original.remove(ModComponents.POLISH_WEAR);
    }
}
