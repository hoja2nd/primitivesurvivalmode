package dev.primitivesurvival.mixin;

import dev.primitivesurvival.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class MiningBlockStateMixin {
    @Inject(method="getDestroySpeed",at=@At("HEAD"),cancellable=true)
    private void primitive$largePotHardness(BlockGetter level,BlockPos pos,CallbackInfoReturnable<Float> ci){
        if(((BlockState)(Object)this).is(net.minecraft.world.level.block.Blocks.DECORATED_POT))ci.setReturnValue(1F);
    }
    @Inject(method="getDestroyProgress",at=@At("HEAD"),cancellable=true)
    private void primitive$forbidden(Player player,BlockGetter level,BlockPos pos,CallbackInfoReturnable<Float> ci){
        var state=(BlockState)(Object)this;
        if(dev.primitivesurvival.tutorial.TutorialRooms.protectedBlock(level,pos)||!SurvivalRules.canBreak(player,state))ci.setReturnValue(0F);
        else if(state.is(net.minecraft.world.level.block.Blocks.OBSIDIAN)||state.is(dev.primitivesurvival.world.Geology.ROCKS.get("obsidian"))){
            var glass=net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState();
            ci.setReturnValue(glass.getDestroyProgress(player,level,pos)*glass.getDestroySpeed(level,pos)/MiningRules.obsidianHardness());
        }
    }
    @Inject(method="getDrops",at=@At("RETURN"),cancellable=true)
    private void primitive$products(LootParams.Builder context,CallbackInfoReturnable<List<ItemStack>> ci){
        ci.setReturnValue(dev.primitivesurvival.tutorial.TutorialNature.drops((BlockState)(Object)this,context,MiningRules.drops((BlockState)(Object)this,context,ci.getReturnValue())));
    }
}
