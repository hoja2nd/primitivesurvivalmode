package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

public final class Revision2834GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void bothColdHearthsMakeOneEmberAndRejectMissingTools(GameTestHelper h){
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var w=h.getLevel();var at=h.absolutePos(new BlockPos(station==Facilities.SMALL?1:5,2,2));w.setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);
            var be=(FacilityBlockEntity)w.getBlockEntity(at);var p=Molar2812GameTests.player(h);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(at));var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;
            check(h,RecipeCatalog.bookEntries().filter(e->be.supports(e.getValue())).findFirst().orElseThrow().getKey().equals(RecipeCatalog.HEARTH_EMBER),"Ember is first in both hearths");
            p.getInventory().setItem(0,new ItemStack(ModItems.PLANT_FIBER,2));
            check(h,!FacilityCrafting.select(p,menu,RecipeCatalog.HEARTH_EMBER).isEmpty()&&p.getInventory().countItem(ModItems.PLANT_FIBER)==2&&be.isEmpty(),"Missing drill consumes and moves nothing");
            p.getInventory().setItem(1,new ItemStack(ModItems.BOW_DRILL));check(h,FacilityCrafting.select(p,menu,RecipeCatalog.HEARTH_EMBER).isEmpty(),"Actual server book selection accepts fiber and drill");
            FacilityBlockEntity.tick(w,at,w.getBlockState(at),be);
            check(h,be.getItem(9).is(ModItems.EMBER)&&be.getItem(9).getCount()==1&&be.burn==0&&!w.getBlockState(at).getValue(BlockStateProperties.LIT)&&p.getInventory().countItem(ModItems.PLANT_FIBER)==1&&ToolWear.damage(p.getInventory().getItem(1))==1,"Cold craft spends one fiber and one drill wear without producing heat");
            for(int i=0;i<4;i++)FacilityBlockEntity.tick(w,at,w.getBlockState(at),be);
            check(h,be.getItem(9).getCount()==1&&ToolWear.damage(p.getInventory().getItem(1))==1,"No repeated craft or tool wear after completion");
        }h.succeed();
    }
    @GameTest public void nativeWaterloggingExtinguishesBothPlacedLampsAndRetainsFuel(GameTestHelper h){
        for(int k=0;k<2;k++){
            var w=h.getLevel();var at=h.absolutePos(new BlockPos(2+k*3,2,2));w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);var block=k==0?Lanterns.BLOCK:Lanterns.STONE_BLOCK;w.setBlock(at,block.defaultBlockState(),3);
            var be=(Lanterns.LanternEntity)w.getBlockEntity(at);be.set(Lanterns.ignite(Lanterns.refill(new ItemStack(k==0?Lanterns.ITEM:Lanterns.STONE_ITEM),LightingClock.now()),LightingClock.now()));
            check(h,w.getBlockState(at).getValue(Lanterns.LIT),"Dry lamp still lights");long before=Lanterns.remaining(be.stack(),LightingClock.now());
            check(h,((SimpleWaterloggedBlock)block).placeLiquid(w,at,w.getBlockState(at),Fluids.WATER.getSource(false)),"Native waterlogging accepts water");be.updateLight();
            check(h,!w.getBlockState(at).getValue(Lanterns.LIT)&&be.deadline==0&&be.fuel>0&&be.fuel<=before&&before-be.fuel<1000,"Water switches off real emission and pauses remaining fuel");
            w.setBlock(at,w.getBlockState(at).setValue(BlockStateProperties.WATERLOGGED,false),3);be.updateLight();check(h,!w.getBlockState(at).getValue(Lanterns.LIT)&&!Lanterns.burning(be.stack(),LightingClock.now()),"Removing water cannot auto-ignite");
        }h.succeed();
    }
}
