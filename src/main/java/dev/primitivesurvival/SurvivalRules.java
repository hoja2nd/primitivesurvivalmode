package dev.primitivesurvival;

import dev.primitivesurvival.crafting.ToolFunctions;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SurvivalRules {
    public static boolean canBreak(Player player, BlockState block) {
        if(player.hasInfiniteMaterials())return true;
        if(block.is(Blocks.ANCIENT_DEBRIS))return !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(player.level())
            && (player.getMainHandItem().is(Items.NETHERITE_PICKAXE)||player.getMainHandItem().is(ModItems.NETHERITE_HAMMER));
        if(block.is(dev.primitivesurvival.fire.Lanterns.BLOCK))return true;
        if(player.getMainHandItem().is(ModItems.STONE_HAMMER)&&MiningRules.stoneBlocked(block))return false;
        if(block.is(BlockTags.LOGS))return ToolFunctions.of(player.getMainHandItem()).contains("axe");
        if(block.is(BlockTags.MINEABLE_WITH_PICKAXE)){
            var held=player.getMainHandItem();
            return held.is(Items.IRON_PICKAXE)||held.is(Items.NETHERITE_PICKAXE)||held.is(ModItems.NETHERITE_HAMMER)||(held.is(ModItems.STONE_HAMMER)||held.is(ModItems.IRON_HAMMER))&&held.isCorrectToolForDrops(block);
        }
        return true;
    }
    public static void initialize() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> canBreak(player, state));
        // Let the native attack swing play. Shared destroy progress is zero for a forbidden
        // target, and BEFORE remains authoritative against forged completion packets.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            var pos = hit.getBlockPos();
            var state = world.getBlockState(pos);
            if (!player.hasInfiniteMaterials() && state.is(Blocks.CRAFTING_TABLE)) {
                if (world.isClientSide()) player.sendOverlayMessage(Component.translatable("primitive.message.use_handcraft"));
                return InteractionResult.FAIL;
            }
            if (!world.isClientSide() && !player.isSpectator() && state.is(BlockTags.LOGS) && world.mayInteract(player, pos)) {
                var stack = player.getItemInHand(hand);
                var main = player.getMainHandItem();
                if (hand == InteractionHand.OFF_HAND && (!stack.is(Items.LEAD) || main.isEmpty() || main.is(Items.LEAD))) return InteractionResult.PASS;
                if (stack.isEmpty() || stack.is(Items.LEAD)) {
                    var result=LeadItem.bindPlayerMobs(player,world,pos);
                    if(result.consumesAction())return result;
                    var knot=LeashFenceKnotEntity.getKnot(world,pos).orElse(null);
                    if(knot!=null)return knot.interact(player,hand,hit.getLocation());
                }
            }
            return InteractionResult.PASS;
        });
    }
}
