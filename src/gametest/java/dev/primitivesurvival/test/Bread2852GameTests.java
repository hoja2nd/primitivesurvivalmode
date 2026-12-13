package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.brewing.BrewingItems;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.food.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.Map;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class Bread2852GameTests {
    @GameTest
    public void campfireBakesPlainAndHerbalDoughWithTheSameResultsAsTheHearth(GameTestHelper h) {
        var player = Bread2851GameTests.player(h);
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(1, 3, 1));
        var state = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
        level.setBlock(pos, state, 3);
        var campfire = (CampfireBlockEntity) level.getBlockEntity(pos);
        var doughs = List.of(new ItemStack(Bread.DOUGH, 2),
            Bread2851GameTests.mixed(player, Items.HONEY_BOTTLE, BrewingItems.GINSENG).copyWithCount(2));
        for (var dough : doughs) {
            player.setItemInHand(InteractionHand.MAIN_HAND, dough);
            var use = state.useItemOn(dough, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            h.assertTrue(use.consumesAction() && dough.getCount() == 1, "The lit campfire accepts one dough from each stack");
        }

        var recipes = RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);
        var bounds = new AABB(pos).inflate(2);
        for (int tick = 0; tick < 599; tick++) CampfireBlockEntity.cookTick(level, pos, state, campfire, recipes);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, bounds).isEmpty(), "Bread finishes at 600 ticks");
        CampfireBlockEntity.cookTick(level, pos, state, campfire, recipes);
        var bread = level.getEntitiesOfClass(ItemEntity.class, bounds).stream().map(ItemEntity::getItem).toList();
        h.assertTrue(bread.size() == 2 && campfire.getItems().stream().allMatch(ItemStack::isEmpty), "Exactly two loaves drop and both slots clear");
        for (var dough : doughs) {
            var expected = Bread.baked(dough);
            h.assertTrue(bread.stream().anyMatch(item -> ItemStack.matches(item, expected)),
                "Campfire bread preserves the hearth result including nutrition and herbal effects");
        }
        h.succeed();
    }

    @GameTest public void returnedBowlsOnlyUseOrdinaryInventoryAndNeverGridOrPouch(GameTestHelper h){
        var p=Bread2851GameTests.player(h);Bread2851GameTests.clear(p);var g=p.inventoryMenu.getCraftSlots();
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        g.setItem(0,new ItemStack(Bread.FLOUR));g.setItem(8,new ItemStack(Stews.WATER_BOWL));HandCrafting.refresh(p);
        h.assertTrue(!HandCrafting.craft(p,Bread2851GameTests.DOUGH,1,Map.of(),false).startsWith("crafted")&&g.getItem(0).is(Bread.FLOUR)&&g.getItem(8).is(Stews.WATER_BOWL)&&p.inventoryMenu.getCarried().isEmpty()&&MaterialPouch.get(p).isEmpty(),"A full ordinary inventory rejects crafting atomically even with free grid cells and an empty material pouch");
        p.getInventory().setItem(3,new ItemStack(ModItems.FIRED_BOWL,15));HandCrafting.refresh(p);
        h.assertTrue(HandCrafting.craft(p,Bread2851GameTests.DOUGH,1,Map.of(),false).equals("crafted:1")&&g.isEmpty()&&p.getInventory().getItem(3).is(ModItems.FIRED_BOWL)&&p.getInventory().getItem(3).getCount()==16&&MaterialPouch.get(p).isEmpty(),"The bowl merges into an existing inventory stack and never enters a crafting or pouch cell");
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("BREAD2852_SERVER_OK directInventory=true noGrid=true noPouch=true fullInventoryAtomic=true stackMerge=true");h.succeed();
    }
}
