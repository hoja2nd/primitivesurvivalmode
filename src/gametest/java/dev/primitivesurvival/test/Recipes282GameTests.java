package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class Recipes282GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    @GameTest public void allSixteenScreenshotLayoutsConsumeExactlyTheirRealMaterials(GameTestHelper h){
        for(var c:Recipe282Cases.all()){
            var p=player(h);Recipe282Cases.manual(p,c);check(h,p.inventoryMenu.getResultSlot().getItem().is(c.output()),"Manual inference shows the exact screenshot output: "+c.name());
            check(h,HandCrafting.craft(p,c.id(),1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(c.output())&&p.inventoryMenu.getCarried().getCount()==1&&p.inventoryMenu.getCraftSlots().isEmpty(),"One real craft consumes exactly the screenshot cells: "+c.name());
            if(c.name().endsWith("_axe"))check(h,p.getInventory().getItem(0).is(ModItems.STONE_KNIFE)&&p.getInventory().getItem(0).getDamageValue()==1,"Existing knife requirement/wear stays separate from materials");
        }h.succeed();
    }
    @GameTest public void everyRockAndThreeDifferentPlanksAutofillTheBowDrill(GameTestHelper h){
        var base=Recipe282Cases.all().stream().filter(c->c.name().equals("bow_drill")).findFirst().orElseThrow();
        for(String rock:List.of("stone","chert","shale","granite","quartzite","hornfels","basalt","limestone","sandstone","obsidian")){
            var cells=base.cells().clone();cells[1]=Recipe282Cases.P+rock+"_pebble";var c=new Recipe282Cases.Case("bow_drill",cells);var p=player(h);Recipe282Cases.supplies(p,c);
            check(h,HandCrafting.select(p,c.id()).isEmpty()&&Recipe282Cases.matches(p,c),"Book must spread three different planks and accept rock: "+rock);
            check(h,HandCrafting.craft(p,c.id(),1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(ModItems.BOW_DRILL)&&p.getInventory().isEmpty()&&p.inventoryMenu.getCraftSlots().isEmpty(),"Mixed planks are really consumed without inventing or requiring a uniform wood type");
        }h.succeed();
    }
    @GameTest public void missingExtraAndMovedIngredientsCannotConsumeOrWearAnything(GameTestHelper h){
        for(var c:Recipe282Cases.all())for(int bad=0;bad<3;bad++){
            var p=player(h);Recipe282Cases.manual(p,c);var g=p.inventoryMenu.getCraftSlots();int full=-1,empty=-1;for(int i=0;i<9;i++)if(c.cells()[i].isEmpty()){if(empty<0)empty=i;}else if(full<0)full=i;
            if(bad==0)g.setItem(full,ItemStack.EMPTY);else if(bad==1)g.setItem(empty,new ItemStack(Items.DIRT));else g.setItem(empty,g.removeItemNoUpdate(full));
            HandCrafting.refresh(p);var before=new ArrayList<ItemStack>();for(int i=0;i<9;i++)before.add(g.getItem(i).copy());
            check(h,!HandCrafting.craft(p,c.id(),1,Map.of(),false).startsWith("crafted"),"Invalid screenshot pattern is rejected: "+c.name()+" mode="+bad);
            for(int i=0;i<9;i++)check(h,ItemStack.matches(before.get(i),g.getItem(i)),"Rejected patterns consume no materials");
            if(c.name().endsWith("_axe"))check(h,p.getInventory().getItem(0).getDamageValue()==0,"Rejected axe cannot wear the knife");
        }h.succeed();
    }
}
