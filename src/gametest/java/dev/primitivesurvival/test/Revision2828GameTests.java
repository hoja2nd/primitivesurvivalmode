package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.RecipeKnowledge;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.metallurgy.Minerals;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import java.util.*;

public final class Revision2828GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    @GameTest public void shortageFeedbackHasAnExactNinetyPercentBoundaryAndNeverApprovesUnderpayment(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.setAttached(MolarReputation.TYPE,128L);var n=Prices2825GameTests.merchant(h.getLevel(),p.position().add(0,0,1));
        var give=new SimpleContainer(10);var take=new SimpleContainer(new ItemStack(Minerals.GOLD_COIN,10));
        for(int count:new int[]{0,8,9,10,11}){
            give.setItem(0,count==0?ItemStack.EMPTY:new ItemStack(Minerals.GOLD_COIN,count));int expected=count==9?8:count>=10?1:2;
            check(h,CampMarket.judgement(n,give,take,p)==expected,"Qualitative boundary at "+count+"/10");
            if(count<10){check(h,CampMarket.exchange(p,n,give,take,()->0)==expected,"Underpayment cannot commit");check(h,give.countItem(Minerals.GOLD_COIN)==count&&take.countItem(Minerals.GOLD_COIN)==10,"Rejected offers keep both trays intact");}
        }
        give.clearContent();take.clearContent();check(h,CampMarket.judgement(n,give,take,p)==0,"Empty trays retain their prompt");n.discard();h.succeed();
    }
    @GameTest public void discoveryIgnoresOnlyTheExistingVolatileComponentsAndReusesItsSnapshot(GameTestHelper h)throws Exception{
        var p=Molar2812GameTests.player(h);p.getInventory().clearContent();var tool=new ItemStack(ModItems.STONE_KNIFE);p.getInventory().setItem(0,tool);RecipeKnowledge.discover(p);
        var cache=RecipeKnowledge.class.getDeclaredField("LAST");cache.setAccessible(true);var seen=(Map<?,?>)cache.get(null);var original=seen.get(p);
        for(int i=0;i<40;i++){tool.set(ModComponents.STONE_WEAR,i%8);tool.set(ModComponents.EMBER_DEADLINE,(long)i);RecipeKnowledge.discover(p);}
        check(h,seen.get(p)==original,"Changing wear/deadlines cannot replace possession snapshots");
        tool.set(DataComponents.CUSTOM_NAME,Component.literal("Renamed"));RecipeKnowledge.discover(p);check(h,seen.get(p)!=original,"Relevant components still invalidate discovery");original=seen.get(p);
        tool.remove(DataComponents.CUSTOM_NAME);RecipeKnowledge.discover(p);check(h,seen.get(p)!=original,"Removing a relevant component invalidates too");original=seen.get(p);
        dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(53,new ItemStack(Items.CLAY_BALL,4));RecipeKnowledge.discover(p);check(h,seen.get(p)!=original,"The final pouch slot participates");h.succeed();
    }
    private static Object legacySnapshot(net.minecraft.server.level.ServerPlayer p){
        var stacks=new ArrayList<ItemStack>();for(int i=0;i<9;i++)stacks.add(p.inventoryMenu.getCraftSlots().getItem(i));for(int i=0;i<36;i++)stacks.add(p.getInventory().getItem(i));for(int i=0;i<54;i++)stacks.add(dev.primitivesurvival.storage.MaterialPouch.get(p).getItem(i));stacks.add(p.getOffhandItem());
        return stacks.stream().map(stack->{var copy=stack.copy();copy.remove(DataComponents.DAMAGE);copy.remove(ModComponents.STONE_WEAR);copy.remove(ModComponents.EMBER_DEADLINE);copy.remove(ModComponents.TORCH_DEADLINE);copy.remove(ModComponents.RESIN_WEAR);return copy;}).toList();
    }
    private static volatile Object sink;
    @SuppressWarnings("unchecked")
    private static void legacyCheck(net.minecraft.server.level.ServerPlayer p,List<ItemStack> previous){
        var current=(List<ItemStack>)legacySnapshot(p);boolean same=true;
        for(int i=0;i<current.size();i++)if(!ItemStack.matches(current.get(i),previous.get(i))){same=false;break;}
        if(!same)throw new AssertionError("Benchmark inventory changed");sink=current;
    }
    @GameTest public void unchangedFullInventoryDiscoveryAllocatesLessThanThePreviousSnapshotPass(GameTestHelper h){
        var p=Molar2812GameTests.player(h);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.IRON_AXE));for(int i=0;i<54;i++)dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(i,new ItemStack(ModItems.STONE_KNIFE));for(int i=0;i<9;i++)p.inventoryMenu.getCraftSlots().setItem(i,new ItemStack(Items.CLAY_BALL));p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Items.IRON_AXE));RecipeKnowledge.discover(p);
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();bean.setThreadAllocatedMemoryEnabled(true);long thread=Thread.currentThread().threadId();
        @SuppressWarnings("unchecked") var previous=(List<ItemStack>)legacySnapshot(p);
        for(int i=0;i<500;i++){legacyCheck(p,previous);RecipeKnowledge.discover(p);}int runs=1000;
        long startBytes=bean.getThreadAllocatedBytes(thread),startTime=System.nanoTime();for(int i=0;i<runs;i++)legacyCheck(p,previous);long oldTime=System.nanoTime()-startTime,oldBytes=bean.getThreadAllocatedBytes(thread)-startBytes;
        startBytes=bean.getThreadAllocatedBytes(thread);startTime=System.nanoTime();for(int i=0;i<runs;i++)RecipeKnowledge.discover(p);long newTime=System.nanoTime()-startTime,newBytes=bean.getThreadAllocatedBytes(thread)-startBytes;
        PrimitiveSurvival.LOGGER.info("DISCOVERY2828_MEASURE runs={} previousBytes={} currentBytes={} previousNanos={} currentNanos={} nonemptySlots=100",runs,oldBytes,newBytes,oldTime,newTime);
        check(h,newBytes<oldBytes*.75,"Unchanged possession checks reduce allocated bytes by at least25% in the controlled100-slot benchmark");h.succeed();
    }
}
