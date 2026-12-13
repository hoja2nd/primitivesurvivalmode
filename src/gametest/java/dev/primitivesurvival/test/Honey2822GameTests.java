package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.bees.Honey;
import dev.primitivesurvival.brewing.PotBrews;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tobacco.Tobacco;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.*;
public final class Honey2822GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static int count(net.minecraft.server.level.ServerPlayer p,Item item){int n=0;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(item))n+=p.getInventory().getItem(i).getCount();return n;}
    private static InteractionResult cut(net.minecraft.server.level.ServerPlayer p,BlockPos at){return p.level().getBlockState(at).useItemOn(p.getMainHandItem(),p.level(),p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false));}
    @GameTest public void everyHoneyLevelAndDaggerMaterialHarvestsOnceAndBottleShearsAndEmptyHiveAreInert(GameTestHelper h){
        var w=h.getLevel();var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,3,3));var area=new AABB(at).inflate(2);
        var knives=BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(s->ToolFunctions.of(s).contains("knife")).toList();
        for(var block:List.of(Blocks.BEE_NEST,Blocks.BEEHIVE))for(var knife:knives)for(int honey=1;honey<=5;honey++){
            for(var e:w.getEntitiesOfClass(ItemEntity.class,area))e.discard();w.setBlock(at,block.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,honey),3);p.setItemInHand(InteractionHand.MAIN_HAND,knife.copy());check(h,cut(p,at).consumesAction(),"Every positive honey level can be cut");var drops=w.getEntitiesOfClass(ItemEntity.class,area);check(h,drops.size()==1&&drops.getFirst().getItem().is(Honey.COMB)&&drops.getFirst().getItem().getCount()==honey&&w.getBlockState(at).getValue(BeehiveBlock.HONEY_LEVEL)==0,"One honey unit produces one comb, with no block loss");check(h,p.getMainHandItem().getDamageValue()==1,"Successful cut wears the native dagger once");check(h,!cut(p,at).consumesAction()&&p.getMainHandItem().getDamageValue()==1&&drops.size()==w.getEntitiesOfClass(ItemEntity.class,area).size(),"Empty hive cannot be harvested or worn repeatedly");
        }
        for(var tool:List.of(Items.GLASS_BOTTLE,Items.SHEARS)){w.setBlock(at,Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,5),3);var stack=new ItemStack(tool,2);p.setItemInHand(InteractionHand.MAIN_HAND,stack);check(h,!cut(p,at).consumesAction()&&stack.getCount()==2&&stack.getDamageValue()==0&&w.getBlockState(at).getValue(BeehiveBlock.HONEY_LEVEL)==5,"Former bottle and shears paths cannot extract or consume anything");}h.succeed();
    }
    @GameTest public void smokeKeepsOccupantsAndUnsmokedCutReleasesAndAngersTheNativeBees(GameTestHelper h){
        var w=h.getLevel();var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,3,3));p.setPos(Vec3.atCenterOf(at.south(2)));
        for(boolean smoked:new boolean[]{true,false}){
            for(var e:w.getEntitiesOfClass(Bee.class,new AABB(at).inflate(8)))e.discard();w.setBlock(at,Blocks.AIR.defaultBlockState(),3);w.setBlock(at,Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,2),3);var hive=(BeehiveBlockEntity)w.getBlockEntity(at);hive.addOccupant(EntityTypes.BEE.create(w,EntitySpawnReason.COMMAND));if(smoked)hive.setAttached(Tobacco.HIVE_SMOKE,Tobacco.now()+600);var neighbor=EntityTypes.BEE.create(w,EntitySpawnReason.COMMAND);neighbor.setPos(Vec3.atCenterOf(at.north(2)));w.addFreshEntity(neighbor);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_KNIFE));check(h,cut(p,at).consumesAction(),"Native cut succeeds");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("HONEY2822_SMOKE smoked={} empty={} neighborTarget={} beeTargets={}",smoked,hive.isEmpty(),neighbor.getTarget(),w.getEntitiesOfClass(Bee.class,new AABB(at).inflate(4)).stream().map(Bee::getTarget).toList());check(h,smoked?!hive.isEmpty()&&neighbor.getTarget()==null:hive.isEmpty()&&w.getEntitiesOfClass(Bee.class,new AABB(at).inflate(4)).stream().anyMatch(b->b!=neighbor&&b.getTarget()==p),"Smoke retains occupants; unsmoked release targets the actual harvesting player");
        }h.succeed();
    }
    @GameTest public void nativeEatingAndEightCombMeadReturnWaxExactlyOnce(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.getFoodData().setFoodLevel(10);var food=new ItemStack(Honey.COMB);var left=food.finishUsingItem(h.getLevel(),p);check(h,left.is(Honey.WAX)&&left.getCount()==1&&p.getFoodData().getFoodLevel()==12,"Native consumption returns one wax and restores one hunger icon");p.getInventory().clearContent();p.getInventory().setItem(10,PotBrews.create("water"));p.getInventory().setItem(11,new ItemStack(Honey.COMB,8));String id="primitive_survival:brewing/prepare_mead_pot";check(h,HandCrafting.select(p,id).isEmpty()&&HandCrafting.craft(p,id,1,Map.of()).equals("crafted:1"),"Existing hand crafting uses eight comb instead of bottles");check(h,count(p,Honey.WAX)==8&&count(p,Items.GLASS_BOTTLE)==0&&count(p,Honey.COMB)==0,"Eight consumed comb yield eight wax, with no extra remainder or bottle");check(h,java.util.stream.IntStream.range(0,p.getInventory().getContainerSize()).mapToObj(p.getInventory()::getItem).anyMatch(s->PotBrews.pot(s)&&PotBrews.content(s).stage().equals("ferment_mead")),"Existing mead timing and pot components are reused");h.succeed();
    }
    @GameTest public void nineCellWaxRefiningAndBothLampRefillsReuseExistingEngines(GameTestHelper h){
        var w=h.getLevel();var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,3,3));w.setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)w.getBlockEntity(at);be.selected="primitive_survival:refine_beeswax";be.burn=10000;for(int i=0;i<9;i++)be.setItem(i,new ItemStack(Honey.WAX));for(int tick=0;tick<200;tick++)FacilityBlockEntity.tick(w,at,w.getBlockState(at),be);check(h,be.getItem(9).is(Honey.REFINED_WAX)&&be.getItem(9).getCount()==9&&be.materials().stream().allMatch(i->be.getItem(i).isEmpty()),"Large hearth heats nine separate cells into exactly nine refined wax");var row=RecipeCatalog.all().get(be.selected);check(h,!new FacilityBlockEntity(at,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState()).supports(row),"Small hearth cannot bypass the nine-cell large-hearth requirement");
        for(var lamp:List.of(Lanterns.BLOCK,Lanterns.STONE_BLOCK)){w.setBlock(at,Blocks.AIR.defaultBlockState(),3);w.setBlock(at,lamp.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Honey.REFINED_WAX,2));var state=w.getBlockState(at);state.useItemOn(p.getMainHandItem(),w,p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false));var light=(Lanterns.LanternEntity)w.getBlockEntity(at);check(h,p.getMainHandItem().getCount()==1&&light.fuel==LightingRules.lanternLifetime(),"Refined wax fills either installed lamp for the same duration as resin");check(h,!Lanterns.lightingFuel(new ItemStack(Honey.WAX))&&Lanterns.lightingFuel(new ItemStack(ModItems.RESIN)),"Only refined wax is a resin-equivalent fuel");}
        var fuel=RecipeCatalog.resolve("primitive_survival:unlit_torch",RecipeCatalog.all().get("primitive_survival:unlit_torch"),true);check(h,fuel.materials().stream().anyMatch(i->i.items().contains("primitive_survival:refined_beeswax_piece")&&i.items().contains("primitive_survival:resin")),"Existing torch recipe accepts both resin and refined wax as one material choice");h.succeed();
    }
}
