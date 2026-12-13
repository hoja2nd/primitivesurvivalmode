package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class FoliagePolishGameTests {
    private static void check(GameTestHelper h,boolean ok,String message){h.assertTrue(ok,Component.literal(message));}
    @GameTest public void willowBarkRequiresRealAxeInEitherHandAndPaysOnce(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);int i=0;
        for(var hand:InteractionHand.values())for(var axe:new Item[]{ModItems.STONE_AXE,ModItems.OBSIDIAN_AXE,Items.IRON_AXE}){
            var at=h.absolutePos(new BlockPos(1+i++*3,280,1));var w=h.getLevel();w.setBlock(at,HerbPlants.WILLOW_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Y),3);var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false);
            w.getBlockState(at).useWithoutItem(w,p,hit);check(h,w.getBlockState(at).getValue(HerbPlants.BARK),"Empty hands must not strip bark");
            p.setItemInHand(hand,new ItemStack(ModItems.STONE_KNIFE));w.getBlockState(at).useItemOn(p.getItemInHand(hand),w,p,hand,hit);check(h,w.getBlockState(at).getValue(HerbPlants.BARK),"A knife cannot replace an axe");
            var tool=new ItemStack(axe);p.setItemInHand(hand,tool);w.getBlockState(at).useItemOn(tool,w,p,hand,hit);check(h,!w.getBlockState(at).getValue(HerbPlants.BARK)&&tool.getDamageValue()==1&&w.getBlockState(at).getValue(RotatedPillarBlock.AXIS)==Direction.Axis.Y,"Actual axe strips once with one native wear and preserves log axis: "+axe+" "+hand);
            long drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(1.4)).stream().filter(e->e.getItem().is(BrewingItems.WILLOW)).mapToLong(e->e.getItem().getCount()).sum();check(h,drops==1,"One strip yields one bark");
            w.getBlockState(at).useItemOn(tool,w,p,hand,hit);check(h,tool.getDamageValue()==1,"Already stripped wood cannot consume more wear or give more bark");
        }h.succeed();
    }
    @GameTest public void hangingWillowWoodHasVerticalEndGrainWithoutChangingTreeDimensions(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(1,100,1));w.setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);check(h,HerbTrees.grow(w,at,RandomSource.create(42),"willow"),"The unchanged willow structure still grows");int hanging=0,leaves=0,minLeaf=100,maxLeaf=0;
        for(int x=-11;x<=11;x++)for(int z=-11;z<=11;z++)for(int y=0;y<25;y++){
            var p=at.offset(x,y,z);var state=w.getBlockState(p);
            if(state.is(HerbPlants.WILLOW_LEAVES)){leaves++;minLeaf=Math.min(minLeaf,y);maxLeaf=Math.max(maxLeaf,y);}
            if((Math.abs(x)==7&&z==0||Math.abs(z)==7&&x==0||Math.abs(x)==5&&Math.abs(z)==5)&&y<12&&state.is(HerbPlants.WILLOW_LOG)&&w.getBlockState(p.above()).is(HerbPlants.WILLOW_LOG)&&w.getBlockState(p.below()).is(HerbPlants.WILLOW_LOG)){
                check(h,state.getValue(RotatedPillarBlock.AXIS)==Direction.Axis.Y,"Every hanging vertical limb presents end grain downward");hanging++;
            }
        }check(h,hanging>=8&&leaves>400&&minLeaf<=6&&maxLeaf>=15,"The giant, low weeping crown retains its dimensions: hanging="+hanging+" leaves="+leaves+" min="+minLeaf+" max="+maxLeaf);h.succeed();
    }
}
