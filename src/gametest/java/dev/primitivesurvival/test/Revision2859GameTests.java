package dev.primitivesurvival.test;

import dev.primitivesurvival.fire.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;

public final class Revision2859GameTests {
    @GameTest public void bothCoinKindsCastInAllSeventyTwoCellPairsAndKeepTheActualMold(GameTestHelper h){
        var at=h.absolutePos(new net.minecraft.core.BlockPos(2,2,2));h.getLevel().setBlock(at,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.LARGE].defaultBlockState(),3);
        var be=(dev.primitivesurvival.metallurgy.FacilityBlockEntity)h.getLevel().getBlockEntity(at);
        for(boolean fake:List.of(false,true))for(int metal=0;metal<9;metal++)for(int mold=0;mold<9;mold++)if(metal!=mold){
            be.clearContent();be.selected="primitive_survival:"+(fake?"counterfeit_gold_coin":"gold_coin");be.progress=239;be.burn=1000;
            var saved=new ItemStack(dev.primitivesurvival.metallurgy.Minerals.COIN_MOLD);saved.set(DataComponents.CUSTOM_NAME,Component.literal("actual mold cell "+mold));
            be.setItem(metal,new ItemStack(fake?dev.primitivesurvival.metallurgy.Minerals.BRASS_INGOT:Items.GOLD_INGOT,2));be.setItem(mold,saved.copy());be.setItem(10,new ItemStack(dev.primitivesurvival.ModItems.EMBER));
            dev.primitivesurvival.metallurgy.FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            h.assertTrue(be.getItem(9).is(fake?dev.primitivesurvival.metallurgy.Minerals.COUNTERFEIT_GOLD_COIN:dev.primitivesurvival.metallurgy.Minerals.GOLD_COIN)&&be.getItem(9).getCount()==9&&be.getItem(metal).getCount()==1&&ItemStack.matches(be.getItem(mold),saved),Component.literal("Two freely placed inputs consume one ingot and retain the same named mold: "+fake+" "+metal+"/"+mold));
            be.setItem(9,new ItemStack(fake?dev.primitivesurvival.metallurgy.Minerals.COUNTERFEIT_GOLD_COIN:dev.primitivesurvival.metallurgy.Minerals.GOLD_COIN,56));
            h.assertTrue(be.plan().crafted()==0&&be.getItem(metal).getCount()==1&&ItemStack.matches(be.getItem(mold),saved),Component.literal("Blocked output never consumes either input"));
            be.setItem(9,ItemStack.EMPTY);be.setItem(mold,ItemStack.EMPTY);h.assertTrue(be.plan()==null,Component.literal("A missing mold prevents casting in every position"));
        }
        h.succeed();
    }
    @GameTest public void plainLargePotHidesDecorationBricksButKeepsStoredItems(GameTestHelper h){
        var pot=new ItemStack(Items.DECORATED_POT);var context=Item.TooltipContext.of(h.getLevel());
        var tips=pot.getTooltipLines(context,null,TooltipFlag.NORMAL);
        h.assertTrue(tips.size()==1,Component.literal("Plain large pot shows its name without four native brick decorations: "+tips));
        pot.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.BRICK,7))));tips=pot.getTooltipLines(context,null,TooltipFlag.NORMAL);
        h.assertTrue(tips.size()==2&&tips.get(1).getString().contains("7"),Component.literal("A real stored brick stack remains visible exactly once: "+tips));h.succeed();
    }
    @GameTest public void bothLampKindsKeepOnlyFuelInformationAtEveryBurnState(GameTestHelper h){
        long now=LightingClock.now();
        for(var item:List.of(Lanterns.ITEM,Lanterns.STONE_ITEM))for(int state=0;state<3;state++){
            var stack=new ItemStack(item);if(state>0)stack=Lanterns.refill(stack,now);if(state==2)stack=Lanterns.ignite(stack,now);
            var tips=stack.getTooltipLines(Item.TooltipContext.of(h.getLevel()),null,TooltipFlag.NORMAL);
            h.assertTrue(tips.size()==2&&tips.get(1).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text&&text.getKey().equals("primitive.lantern.fuel"),Component.literal("Name plus fuel only, including empty/filled/lit states: "+tips));
        }
        h.succeed();
    }
}
