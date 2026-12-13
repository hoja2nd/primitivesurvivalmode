package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.food.Stews;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;

public final class Pumpkin281GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    private static void ticks(GameTestHelper h,FacilityBlockEntity be,int ticks){for(int i=0;i<ticks;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void bothHearthsMakeNineSlicesAndRefuseToOverflowTheOutput(GameTestHelper h){
        var pumpkin=Stews.GRILLED.get("roasted_pumpkin");
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);
            be.selected="primitive_survival:hearth/primitive_survival/roast_roasted_pumpkin";be.setItem(4,new ItemStack(Items.PUMPKIN,3));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));
            ticks(h,be,199);check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==3,"Pumpkin still needs the original200 heat ticks");ticks(h,be,1);
            check(h,be.getItem(9).is(pumpkin)&&be.getItem(9).getCount()==9&&be.getItem(4).getCount()==2,"One full pumpkin becomes exactly nine slices in either hearth");
            be.setItem(9,new ItemStack(pumpkin,60));ticks(h,be,220);check(h,be.getItem(9).getCount()==60&&be.getItem(4).getCount()==2,"Insufficient room for all nine slices must consume no pumpkin");
            be.setItem(9,new ItemStack(pumpkin,55));ticks(h,be,200);check(h,be.getItem(9).getCount()==64&&be.getItem(4).getCount()==1,"Nine slices exactly fill the remaining stack space");
        }h.succeed();
    }
    @GameTest public void seaPickleCannotCookIntoLimeDyeButBothFoodRecipesRemain(GameTestHelper h){
        var input=new SingleRecipeInput(new ItemStack(Items.SEA_PICKLE));int recipes=0;
        for(var holder:h.getLevel().getServer().getRecipeManager().getRecipes())if(holder.value() instanceof AbstractCookingRecipe cooking&&cooking.input().test(input.item())){
            var result=cooking.assemble(input);check(h,!result.is(Items.DYE.pick(net.minecraft.world.item.DyeColor.LIME)),"No native cooking route can turn sea cucumber into lime dye");
            if(holder.id().identifier().toString().equals("primitive_survival:roast_cooked_sea_pickle")||holder.id().identifier().toString().equals("primitive_survival:campfire_cooked_sea_pickle")){check(h,result.is(Stews.GRILLED.get("cooked_sea_pickle")),"The existing roasted sea cucumber food remains intact");recipes++;}
        }
        check(h,recipes==2,"Smelting and campfire food recipes both remain registered");
        check(h,RecipeCatalog.all().values().stream().noneMatch(row->row.has("native_recipe")&&row.get("native_recipe").getAsString().equals("minecraft:lime_dye_from_smelting")),"Removed cooking recipe cannot appear in either hearth or the old furnace catalog");
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.selected="primitive_survival:hearth/primitive_survival/roast_cooked_sea_pickle";be.setItem(4,new ItemStack(Items.SEA_PICKLE));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL));ticks(h,be,200);check(h,be.getItem(9).is(Stews.GRILLED.get("cooked_sea_pickle"))&&be.getItem(9).getCount()==1&&be.getItem(4).isEmpty(),"Both real hearths cook sea cucumber into food after dye removal");
        }
        h.succeed();
    }
}
