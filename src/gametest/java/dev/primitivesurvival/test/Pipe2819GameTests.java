package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tobacco.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
public final class Pipe2819GameTests {
    @GameTest public void exhaustedPipeRequiresReleaseBeforeFillingOrLightingAgain(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();var s=Tobacco.ignite(Tobacco.fill(new ItemStack(Tobacco.PIPE)));s.set(Tobacco.FUEL,new PipeFuel(5,true,Tobacco.now()));p.setItemInHand(InteractionHand.MAIN_HAND,s);p.getInventory().setItem(20,new ItemStack(Tobacco.POWDER,2));p.getInventory().setItem(21,new ItemStack(ModItems.EMBER));s.use(p.level(),p,InteractionHand.MAIN_HAND);s.getItem().onUseTick(p.level(),p,s,199);check(h,!p.isUsingItem()&&p.getAttachedOrElse(Tobacco.LOCK,false)&&Tobacco.fuel(s).remaining(Tobacco.now())==0,"Running out of fuel ends inhalation and requires a real key release");for(int i=0;i<12;i++)check(h,!p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND).consumesAction(),"Repeated held-use attempts cannot refill or ignite");check(h,p.getInventory().getItem(20).getCount()==2&&p.getInventory().getItem(21).is(ModItems.EMBER),"Held use spends no powder or ignition");p.setAttached(Tobacco.LOCK,false);p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND);check(h,Tobacco.fuel(p.getMainHandItem()).units()==12000&&!Tobacco.lit(p.getMainHandItem())&&p.getInventory().getItem(20).getCount()==1,"A fresh click fills only after release");p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND);check(h,Tobacco.lit(p.getMainHandItem())&&p.getInventory().getItem(21).isEmpty(),"The following fresh click lights the filled pipe");h.succeed();
    }
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    @GameTest public void ownedPowderFillsEitherHandFromInventoryOrPouchAndNeverAutoLights(GameTestHelper h){
        var p=Molar2812GameTests.player(h);
        for(var hand:InteractionHand.values())for(int location=0;location<3;location++){
            p.getInventory().clearContent();MaterialPouch.get(p).clearContent();var pipe=new ItemStack(Tobacco.PIPE);pipe.set(DataComponents.CUSTOM_NAME,Component.literal("Owned pipe"));p.setItemInHand(hand,pipe);var powder=new ItemStack(Tobacco.POWDER,3);if(location==0)p.setItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND,powder);else if(location==1)p.getInventory().setItem(20,powder);else MaterialPouch.get(p).setItem(24,powder);p.getInventory().setItem(21,new ItemStack(ModItems.EMBER));
            check(h,pipe.use(p.level(),p,hand).consumesAction()&&powder.getCount()==2&&Tobacco.fuel(p.getItemInHand(hand)).units()==12000&&!Tobacco.lit(p.getItemInHand(hand))&&p.getItemInHand(hand).getHoverName().getString().equals("Owned pipe"),"Exactly one owned powder fills the same named pipe; filling does not light it");
            p.getItemInHand(hand).use(p.level(),p,hand);check(h,powder.getCount()==2&&Tobacco.lit(p.getItemInHand(hand)),"A subsequent click ignites without wasting another powder");p.stopUsingItem();
        }h.succeed();
    }
    @GameTest public void rawAndDriedLeavesCannotBypassGrindingAndPartialFuelCannotBeRefilled(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Tobacco.PIPE));p.getInventory().setItem(20,new ItemStack(Tobacco.LEAF,2));MaterialPouch.get(p).setItem(24,new ItemStack(Tobacco.DRIED,2));check(h,!p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND).consumesAction()&&Tobacco.fuel(p.getMainHandItem()).units()==0,"Only powder is a valid filling material");var partial=Tobacco.fill(p.getMainHandItem());partial.set(Tobacco.FUEL,new PipeFuel(100,false,Tobacco.now()));p.setItemInHand(InteractionHand.MAIN_HAND,partial);p.getInventory().setItem(20,new ItemStack(Tobacco.POWDER,2));partial.use(p.level(),p,InteractionHand.MAIN_HAND);check(h,Tobacco.fuel(partial).units()==100&&p.getInventory().getItem(20).getCount()==2,"A partial pipe does not consume powder or overwrite its remainder");h.succeed();
    }
    @GameTest public void nativeUseEffectsKeepFullWalkingSpeedAndTooltipOnlyShowsRemainingFuel(GameTestHelper h){
        var p=Molar2812GameTests.player(h);for(var s:List.of(new ItemStack(Tobacco.PIPE),Tobacco.fill(new ItemStack(Tobacco.PIPE)),Tobacco.ignite(Tobacco.fill(new ItemStack(Tobacco.PIPE))))){var use=s.get(DataComponents.USE_EFFECTS);check(h,use.speedMultiplier()==1&&!use.canSprint(),"Native use component keeps full walking but forbids sprint");var tips=new ArrayList<Component>();s.getItem().appendHoverText(s,Item.TooltipContext.of(h.getLevel()),net.minecraft.world.item.component.TooltipDisplay.DEFAULT,tips::add,TooltipFlag.NORMAL);check(h,tips.size()==1&&tips.getFirst().getString().contains("%"),"Exactly one fuel line remains in the pipe's extra tooltip");}p.setItemInHand(InteractionHand.MAIN_HAND,Tobacco.ignite(Tobacco.fill(new ItemStack(Tobacco.PIPE))));check(h,Tobacco.light(p,p.getMainHandItem())==3,"Lit idle pipe has weak light");p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND);p.setSprinting(true);check(h,!p.isSprinting()&&Tobacco.light(p,p.getMainHandItem())==6,"Actual inhaling increases light and rejects sprint");p.stopUsingItem();check(h,Tobacco.light(p,p.getMainHandItem())==3,"Release immediately restores weak light");h.succeed();
    }
}
