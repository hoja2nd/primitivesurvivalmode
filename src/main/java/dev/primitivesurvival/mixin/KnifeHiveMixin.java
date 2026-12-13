package dev.primitivesurvival.mixin;
import dev.primitivesurvival.crafting.ToolFunctions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** Cut the whole native hive with a functional knife, without copying or releasing its bees twice. */
@Mixin(BeehiveBlock.class)
public abstract class KnifeHiveMixin {
    @Unique private static boolean primitive$knife(ItemStack tool){return ToolFunctions.of(tool).contains("knife");}
    @Inject(method="useItemOn",at=@At("HEAD"),cancellable=true)
    private void primitive$cutHoney(ItemStack tool,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> ci){
        if(tool.is(Items.GLASS_BOTTLE)||tool.is(Items.SHEARS)){ci.setReturnValue(InteractionResult.FAIL);return;}
        if(!primitive$knife(tool))return;
        int honey=state.getValue(BeehiveBlock.HONEY_LEVEL);
        if(honey==0){ci.setReturnValue(InteractionResult.FAIL);return;}
        if(!level.isClientSide()){
            dev.primitivesurvival.bees.Honey.dropTowardPlayer(level,pos,player,honey);
            level.playSound(null,pos,SoundEvents.HONEY_BLOCK_BREAK,SoundSource.BLOCKS,1F,1F);
            var used=tool.getItem();tool.hurtAndBreak(1,player,hand.asEquipmentSlot());player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(used));level.gameEvent(player,GameEvent.SHEAR,pos);
            var self=(BeehiveBlock)(Object)this;
            if(net.minecraft.world.level.block.CampfireBlock.isSmokeyPos(level,pos))self.resetHoneyLevel(level,state,pos);
            else{self.releaseBeesAndResetHoneyLevel(level,state,pos,player,BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);dev.primitivesurvival.bees.Honey.anger(level,pos,player);}
        }
        ci.setReturnValue(InteractionResult.SUCCESS);
    }
    @Inject(method="getDrops",at=@At("RETURN"),cancellable=true)
    private void primitive$wholeHive(BlockState state,LootParams.Builder context,CallbackInfoReturnable<List<ItemStack>> ci){
        var value=context.getOptionalParameter(LootContextParams.TOOL);
        var tool=value instanceof ItemStack s?s:value instanceof ItemStackTemplate t?t.create():ItemStack.EMPTY;
        if(!primitive$knife(tool)){ci.setReturnValue(List.of());return;}
        var stack=new ItemStack(state.getBlock());
        if(context.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BeehiveBlockEntity hive)stack.applyComponents(hive.collectComponents());
        stack.set(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY.with(BeehiveBlock.HONEY_LEVEL,state.getValue(BeehiveBlock.HONEY_LEVEL)));
        ci.setReturnValue(List.of(stack));
    }
    @ModifyExpressionValue(method="playerDestroy",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/enchantment/EnchantmentHelper;hasTag(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/tags/TagKey;)Z"))
    private boolean primitive$keepOccupants(boolean original,ServerLevel level,ServerPlayer player,BlockPos pos,BlockState state,BlockEntity entity,ItemStack tool){return original||primitive$knife(tool);}
    @Inject(method="playerDestroy",at=@At("TAIL"))
    private void primitive$cutSound(ServerLevel level,ServerPlayer player,BlockPos pos,BlockState state,BlockEntity entity,ItemStack tool,CallbackInfo ci){if(primitive$knife(tool))level.playSound(null,pos,SoundEvents.SHEEP_SHEAR,SoundSource.BLOCKS,1F,1F);}
    @ModifyExpressionValue(method="playerWillDestroy",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;preventsBlockDrops()Z"))
    private boolean primitive$creativeOtherToolsDropNothing(boolean original,Level level,BlockPos pos,BlockState state,Player player){return original&&primitive$knife(player.getMainHandItem());}
}
