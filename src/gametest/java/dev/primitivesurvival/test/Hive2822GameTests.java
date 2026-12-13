package dev.primitivesurvival.test;
import dev.primitivesurvival.crafting.ToolFunctions;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.*;
public final class Hive2822GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static List<ItemStack> knives(){return BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(s->ToolFunctions.of(s).contains("knife")).toList();}
    @GameTest public void onlyFunctionalKnivesDropOneWholeNativeHiveIncludingBeesAndHoney(GameTestHelper h){
        var w=h.getLevel();var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,3,3));check(h,knives().size()==5,"All five existing dagger materials share the function tag");
        var tools=new ArrayList<ItemStack>(knives());tools.addAll(List.of(ItemStack.EMPTY,new ItemStack(Items.SHEARS),new ItemStack(Items.IRON_AXE),new ItemStack(Items.IRON_PICKAXE),new ItemStack(Items.STICK)));
        var silk=new ItemStack(Items.DIAMOND_AXE);silk.enchant(w.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),1);tools.add(silk);
        for(var block:List.of(Blocks.BEE_NEST,Blocks.BEEHIVE))for(int honey:new int[]{0,5}){
            var state=block.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,honey);w.setBlock(at,Blocks.AIR.defaultBlockState(),3);w.setBlock(at,state,3);var be=(BeehiveBlockEntity)w.getBlockEntity(at);be.addOccupant(EntityTypes.BEE.create(w,EntitySpawnReason.COMMAND));
            for(var tool:tools){var drops=Block.getDrops(state,w,at,be,p,tool);if(!ToolFunctions.of(tool).contains("knife")){check(h,drops.isEmpty(),"Hands, shears, other tools and Silk Touch yield no hive");continue;}
                check(h,drops.size()==1&&drops.getFirst().is(block.asItem())&&drops.getFirst().getCount()==1,"Each knife yields one exact native block");var stack=drops.getFirst();check(h,stack.get(DataComponents.BEES).bees().size()==1&&stack.get(DataComponents.BLOCK_STATE).apply(block.defaultBlockState()).getValue(BeehiveBlock.HONEY_LEVEL)==honey,"Native components retain the sole occupant and exact honey level");
                var placed=new BeehiveBlockEntity(at,state);placed.applyComponentsFromItemStack(stack);check(h,placed.getOccupantCount()==1,"Native placement reads the saved occupant");
            }
        }h.succeed();
    }
    @GameTest public void actualSurvivalBreakDoesNotDuplicateBeesAndCreativeOtherToolsDropNothing(GameTestHelper h){
        var w=h.getLevel();var p=Molar2812GameTests.player(h);var at=h.absolutePos(new BlockPos(3,3,3));var area=new AABB(at).inflate(2);p.setGameMode(GameType.SURVIVAL);
        for(var block:List.of(Blocks.BEE_NEST,Blocks.BEEHIVE))for(boolean knife:new boolean[]{true,false}){
            for(var e:w.getEntitiesOfClass(ItemEntity.class,area))e.discard();for(var e:w.getEntitiesOfClass(Bee.class,area))e.discard();w.setBlock(at,block.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,5),3);var be=(BeehiveBlockEntity)w.getBlockEntity(at);be.addOccupant(EntityTypes.BEE.create(w,EntitySpawnReason.COMMAND));p.setItemInHand(InteractionHand.MAIN_HAND,knife?knives().getFirst().copy():new ItemStack(Items.IRON_AXE));check(h,p.gameMode.destroyBlock(at),"Actual native survival destruction succeeds");var drops=w.getEntitiesOfClass(ItemEntity.class,area);check(h,drops.size()==(knife?1:0),"No extra honeycomb, duplicate hive or other-tool loot");if(knife)check(h,drops.getFirst().getItem().get(DataComponents.BEES).bees().size()==1&&w.getEntitiesOfClass(Bee.class,area).isEmpty(),"Stored bee is not also released into the world");
        }
        for(var e:w.getEntitiesOfClass(ItemEntity.class,area))e.discard();p.setGameMode(GameType.CREATIVE);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));w.setBlock(at,Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,5),3);((BeehiveBlockEntity)w.getBlockEntity(at)).addOccupant(EntityTypes.BEE.create(w,EntitySpawnReason.COMMAND));check(h,p.gameMode.destroyBlock(at)&&w.getEntitiesOfClass(ItemEntity.class,area).isEmpty(),"Creative's native populated-hive exception cannot bypass the other-tool rule");h.succeed();
    }
}
