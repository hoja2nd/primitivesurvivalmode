package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class CoinageGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static FacilityBlockEntity hearth(GameTestHelper h,int kind,int x){
        var at=h.absolutePos(new BlockPos(x,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[kind].defaultBlockState(),3);
        var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,8));return be;
    }
    private static void ticks(GameTestHelper h,FacilityBlockEntity be,int n){for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void tinAndLeadReduceInEitherHearthAndNineNuggetsRequireLargeHearth(GameTestHelper h){
        int x=1;
        for(int kind:new int[]{Facilities.SMALL,Facilities.LARGE})for(boolean tin:new boolean[]{true,false}){
            var be=hearth(h,kind,x);x+=4;var nugget=tin?Minerals.TIN_NUGGET:Minerals.LEAD_NUGGET;
            be.setItem(4,new ItemStack(tin?Minerals.CASSITERITE:Minerals.GALENA));ticks(h,be,239);check(h,be.getItem(9).isEmpty(),"Reduction is timed");ticks(h,be,1);
            check(h,be.getItem(9).is(nugget)&&be.getItem(9).getCount()==1&&be.getItem(4).isEmpty(),"One ore mineral yields one nugget in either hearth");
        }
        for(boolean tin:new boolean[]{true,false}){
            var be=hearth(h,Facilities.LARGE,x);x+=4;var nugget=tin?Minerals.TIN_NUGGET:Minerals.LEAD_NUGGET;
            for(int i=0;i<8;i++)be.setItem(i,new ItemStack(nugget));ticks(h,be,250);check(h,be.getItem(9).isEmpty(),"Eight nuggets never consolidate");be.setItem(8,new ItemStack(nugget));ticks(h,be,240);
            check(h,be.getItem(9).is(tin?Minerals.TIN_INGOT:Minerals.LEAD_INGOT)&&be.getItem(9).getCount()==1,"Nine separate cells yield one ingot");for(int i=0;i<9;i++)check(h,be.getItem(i).isEmpty(),"All nine nuggets consumed exactly once");
        }h.succeed();
    }
    @GameTest public void bronzeAndBrassUseExactRatiosOnlyInTheLargeHearth(GameTestHelper h){
        int x=1;
        for(boolean brass:new boolean[]{false,true}){
            var be=hearth(h,Facilities.LARGE,x);x+=4;be.setItem(3,new ItemStack(Items.COPPER_INGOT));be.setItem(5,new ItemStack(brass?Minerals.ZINC_NUGGET:Minerals.TIN_NUGGET,brass?3:1));
            if(brass){ticks(h,be,260);check(h,be.getItem(9).isEmpty()&&be.getItem(3).getCount()==1,"Three zinc cannot make brass");be.getItem(5).grow(1);}
            ticks(h,be,240);check(h,be.getItem(9).is(brass?Minerals.BRASS_INGOT:Minerals.BRONZE_INGOT)&&be.getItem(9).getCount()==1&&be.getItem(3).isEmpty()&&be.getItem(5).isEmpty(),"Exact copper-one plus tin-one/zinc-four alloy");
            var small=hearth(h,Facilities.SMALL,x);x+=4;small.selected="primitive_survival:"+(brass?"brass":"bronze")+"_ingot";check(h,small.plan()==null,"Small hearth cannot make alloys");
        }h.succeed();
    }
    @GameTest public void crossClayPatternCraftsUnfiredMoldAndFiringIsRequired(GameTestHelper h){
        var row=RecipeCatalog.all().get("primitive_survival:unfired_coin_mold");var recipe=RecipeCatalog.resolve("primitive_survival:unfired_coin_mold",row,true);var grid=new SimpleContainer(9);
        for(int slot:new int[]{1,3,5,7})grid.setItem(slot,new ItemStack(Items.CLAY_BALL));check(h,RecipeLayout.forGrid(row,recipe,grid)!=null,"Human slots 2/4/6/8 are the exact clay cross");grid.setItem(1,ItemStack.EMPTY);grid.setItem(0,new ItemStack(Items.CLAY_BALL));check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"Wrong four-clay pattern is rejected");
        var be=hearth(h,Facilities.SMALL,1);be.setItem(4,new ItemStack(Minerals.UNFIRED_COIN_MOLD));ticks(h,be,199);check(h,be.getItem(9).isEmpty(),"Mold must actually fire");ticks(h,be,1);check(h,be.getItem(9).is(Minerals.COIN_MOLD),"Fired reusable mold produced");
        var large=hearth(h,Facilities.LARGE,5);large.setItem(3,new ItemStack(Items.GOLD_INGOT));large.setItem(5,new ItemStack(Minerals.UNFIRED_COIN_MOLD));ticks(h,large,250);check(h,large.getItem(FacilityBlockEntity.outputSlot(5)).is(Minerals.COIN_MOLD)&&large.getItem(3).is(Items.GOLD_INGOT),"Unfired mold only fires into a mold; gold is not consumed and no coins appear");h.succeed();
    }
    @GameTest public void oneMoldAutofillsMultipleBatchesAndBlockedOutputIsAtomic(GameTestHelper h){
        for(boolean fake:new boolean[]{false,true}){
            var be=hearth(h,Facilities.LARGE,fake?6:1);var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));p.getInventory().clearContent();var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;
            var mold=new ItemStack(Minerals.COIN_MOLD);mold.set(DataComponents.CUSTOM_NAME,Component.literal("Preserved mold"));p.getInventory().setItem(0,mold);p.getInventory().setItem(1,new ItemStack(fake?Minerals.BRASS_INGOT:Items.GOLD_INGOT,2));String id="primitive_survival:"+(fake?"counterfeit_gold_coin":"gold_coin");
            check(h,FacilityCrafting.select(p,menu,id).isEmpty()&&FacilityCrafting.select(p,menu,id).isEmpty()&&be.batch==2,"Two book batches require only one mold");check(h,be.getItem(5).getCount()==1&&be.getItem(3).getCount()==2,"One reusable mold and two consumable ingots auto-fill");
            be.setItem(9,new ItemStack(fake?Minerals.COUNTERFEIT_GOLD_COIN:Minerals.GOLD_COIN,56));ticks(h,be,300);check(h,be.getItem(3).getCount()==2&&be.getItem(5).getCount()==1&&be.progress==0,"Nine coins cannot fit into 56; no material or mold changes");be.setItem(9,ItemStack.EMPTY);ticks(h,be,480);
            check(h,be.getItem(9).getCount()==18&&be.getItem(9).is(fake?Minerals.COUNTERFEIT_GOLD_COIN:Minerals.GOLD_COIN)&&be.getItem(3).isEmpty()&&be.batch==0,"Two real heat cycles yield eighteen matching coins");check(h,ItemStack.isSameItemSameComponents(be.getItem(5),mold)&&be.getItem(5).getCount()==1,"Original mold and all components remain exactly once");
        }h.succeed();
    }
    @GameTest public void inProgressCastingSavesAndMissingMoldCannotFinish(GameTestHelper h){
        var be=hearth(h,Facilities.LARGE,1);be.setItem(3,new ItemStack(Items.GOLD_INGOT));be.setItem(5,new ItemStack(Minerals.COIN_MOLD));ticks(h,be,100);check(h,be.progress==100,"Casting has real progress");
        var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(FacilityBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),tag,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
        check(h,loaded.progress==100&&loaded.getItem(5).is(Minerals.COIN_MOLD),"Progress and mold survive native block-entity encoding");loaded.setItem(5,ItemStack.EMPTY);ticks(h,loaded,300);check(h,loaded.getItem(9).isEmpty()&&loaded.getItem(3).is(Items.GOLD_INGOT),"Removing the mold prevents completion without consuming ingot");loaded.setItem(5,new ItemStack(Minerals.COIN_MOLD));ticks(h,loaded,240);check(h,loaded.getItem(9).getCount()==9&&loaded.getItem(5).getCount()==1,"Restored mold permits exactly one paid batch");h.succeed();
    }
}
