package dev.primitivesurvival.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class LogLeashGameTests {
    @GameTest public void nativeLeadCanTransferToEveryTaggedLog(GameTestHelper helper) {
        var world = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(pos.south(2)));
        var animal = EntityTypes.COW.create(world, EntitySpawnReason.COMMAND);
        animal.setPos(Vec3.atBottomCenterOf(pos.east(2)));
        animal.setNoAi(true);
        world.addFreshEntity(animal);
        var click = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.5), Direction.SOUTH, pos, false);
        int testedLogs = 0;
        for (var entry : BuiltInRegistries.BLOCK.getTagOrEmpty(BlockTags.LOGS)) {
            world.setBlockAndUpdate(pos, entry.value().defaultBlockState());
            animal.setLeashedTo(player, true);
            var result = player.gameMode.useItemOn(player, world, ItemStack.EMPTY, InteractionHand.MAIN_HAND, click);
            check(helper, result.consumesAction() && animal.getLeashHolder() instanceof LeashFenceKnotEntity knot
                && knot.getPos().equals(pos) && knot.survives()
                && LeashFenceKnotEntity.getKnot(world, pos).orElse(null) == knot,
                "Empty-hand binding attaches to " + entry.value());
            testedLogs++;
        }
        check(helper, testedLogs >= 40, "The check covers the full log tag, including modded and stripped variants");

        animal.setLeashedTo(player, true);
        world.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        player.gameMode.useItemOn(player, world, ItemStack.EMPTY, InteractionHand.MAIN_HAND, click);
        check(helper, animal.getLeashHolder() == player && LeashFenceKnotEntity.getKnot(world, pos).isEmpty(), "Planks are not anchors");

        world.setBlockAndUpdate(pos, Blocks.OAK_FENCE.defaultBlockState());
        player.gameMode.useItemOn(player, world, ItemStack.EMPTY, InteractionHand.MAIN_HAND, click);
        check(helper, animal.getLeashHolder() instanceof LeashFenceKnotEntity fenceKnot && fenceKnot.survives(), "Native fence binding still works");

        animal.setLeashedTo(player, true);
        world.setBlockAndUpdate(pos, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        world.setBlockAndUpdate(pos.above(), Blocks.SPRUCE_LOG.defaultBlockState());
        var lead = new ItemStack(Items.LEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        player.setItemInHand(InteractionHand.OFF_HAND, lead);
        player.gameMode.useItemOn(player, world, lead, InteractionHand.OFF_HAND, click);
        var knot = LeashFenceKnotEntity.getKnot(world, pos).orElseThrow();
        check(helper, animal.getLeashHolder() == knot && lead.getCount() == 1, "Offhand lead attaches to a stacked log without spending an extra lead");
        world.removeBlock(pos, false);
        for (int tick = 0; tick <= 100; tick++) knot.tick();
        Leashable.tickLeash(world, animal);
        check(helper, knot.isRemoved() && animal.getLeashHolder() == null, "Breaking the log releases the leash through native cleanup");
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("LOG_LEASH_SERVER_OK taggedLogs={}", testedLogs);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, Component.literal(message));
    }
}
