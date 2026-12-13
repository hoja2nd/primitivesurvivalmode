package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class Bowl2714GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void handClayRecipeStillMakesOnlyTheUnfiredBowl(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.getInventory().setItem(0,new ItemStack(Items.CLAY_BALL,3));
        HandCrafting.select(p,"primitive_survival:clay_bowl");check(h,p.inventoryMenu.getResultSlot().getItem().is(ModItems.CLAY_BOWL),"The book shows only the unfired result");
        check(h,HandCrafting.craft(p,"primitive_survival:clay_bowl",1,java.util.Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCraftSlots().isEmpty(),"Exactly the original three clay balls make one raw bowl");
        check(h,ModItems.CLAY_BOWL!=ModItems.FIRED_BOWL&&new ItemStack(ModItems.FIRED_BOWL).getMaxStackSize()==16,"Unfired and fired are distinct stackable items");
        check(h,RecipeCatalog.all().values().stream().filter(j->j.getAsJsonObject("result").get("item").getAsString().equals("primitive_survival:fired_bowl")).allMatch(j->j.get("station").getAsString().equals("hearth")||j.get("station").getAsString().equals("furnace")),"Hand crafting cannot bypass firing");h.succeed();
    }
    @GameTest public void bothHearthsRequireHeatAndTwoHundredTicksForOneBowl(GameTestHelper h){
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);
            be.selected="primitive_survival:hearth/primitive_survival/clay_bowl_firing";be.setItem(4,new ItemStack(ModItems.CLAY_BOWL));
            for(int i=0;i<220;i++)FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getItem(9).isEmpty()&&be.getItem(4).is(ModItems.CLAY_BOWL),"No fuel or ignition cannot fire a bowl");
            be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL));
            for(int i=0;i<199;i++)FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1,"Firing cannot complete before tick200");FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getItem(4).isEmpty()&&be.getItem(9).is(ModItems.FIRED_BOWL)&&be.getItem(9).getCount()==1,"Either real hearth consumes one raw bowl for one fired bowl");
        }h.succeed();
    }
}
