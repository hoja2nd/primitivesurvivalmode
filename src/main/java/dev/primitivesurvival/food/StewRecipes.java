package dev.primitivesurvival.food;

import com.google.gson.JsonObject;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.PotBrews;
import dev.primitivesurvival.crafting.CraftingEngine;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;

/** Dynamic layout/output adapters around the existing transaction and heating engines. */
public final class StewRecipes {
    public static boolean operation(JsonObject row,String op){return row!=null&&row.has("operation")&&row.get("operation").getAsString().equals(op);}
    public static boolean mix(JsonObject row){return operation(row,"stew_mix");}
    private static ItemStack cookingInput(Container grid){
        var slots=grid instanceof FacilityBlockEntity be?be.materials():Set.of(0,1,2,3,4,5,6,7,8);
        for(int slot:slots)if(Stews.isRaw(grid.getItem(slot)))return grid.getItem(slot);return ItemStack.EMPTY;
    }
    public static boolean validMaterial(JsonObject row,ItemStack stack){
        if(mix(row))return stack.is(Stews.WATER_BOWL)||FoodRules.profile(stack)!=null;
        return !operation(row,"stew_cook")||Stews.isRaw(stack);
    }
    public static boolean validInputs(JsonObject row,Container grid){return !operation(row,"stew_cook")||!cookingInput(grid).isEmpty();}
    public static CraftingEngine.Recipe forGrid(CraftingEngine.Recipe base,Container grid){
        if(!grid.getItem(4).is(Stews.WATER_BOWL))return null;
        var positioned=new ArrayList<CraftingEngine.Ingredient>();positioned.add(new CraftingEngine.Ingredient(Set.of("primitive_survival:water_clay_bowl"),1,Set.of(4)));
        for(int i=0;i<9;i++)if(i!=4&&!grid.getItem(i).isEmpty()){
            var stack=grid.getItem(i);if(FoodRules.profile(stack)==null)return null;
            positioned.add(new CraftingEngine.Ingredient(Set.of(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()),1,Set.of(i)));
        }
        if(positioned.size()<2)return null;return new CraftingEngine.Recipe(base.id(),base.category(),positioned,base.alternatives(),base.station(),base.result());
    }
    public static ItemStack output(JsonObject row,Container grid){
        if(mix(row)){
            if(!grid.getItem(4).is(Stews.WATER_BOWL))return new ItemStack(Stews.STEW);
            int parts=0;for(int i=0;i<9;i++)if(i!=4&&!grid.getItem(i).isEmpty()){if(FoodRules.profile(grid.getItem(i))==null)return new ItemStack(Stews.STEW);parts++;}
            return parts==0?new ItemStack(Stews.STEW):Stews.prepared(FoodRules.contents(grid));
        }
        if(operation(row,"stew_cook")){
            var source=cookingInput(grid);return source.isEmpty()?new ItemStack(Stews.STEW):Stews.heat(source);
        }return ItemStack.EMPTY;
    }
    private static boolean put(List<ItemStack> replacements,int slot,ItemStack moving){
        var target=replacements.get(slot);if(target.isEmpty()){replacements.set(slot,moving.split(Math.min(moving.getMaxStackSize(),moving.getCount())));return moving.isEmpty();}
        if(ItemStack.isSameItemSameComponents(target,moving)){int n=Math.min(moving.getCount(),target.getMaxStackSize()-target.getCount());target.grow(n);moving.shrink(n);}return moving.isEmpty();
    }
    /** Return native containers and a partly used vinegar pot before committing ANY inventory. */
    public static boolean remainders(JsonObject row,ServerPlayer player,int crafts,List<ItemStack> replacements){
        if(!mix(row)&&!operation(row,"verdigris"))return true;
        return returnContainers(player,crafts,replacements,false);
    }
    public static boolean returnContainers(ServerPlayer player,int crafts,List<ItemStack> replacements,boolean waterBowl){
        for(int slot=0;slot<9;slot++)if(waterBowl||slot!=4||PotBrews.pot(player.inventoryMenu.getCraftSlots().getItem(slot))){
            var source=player.inventoryMenu.getCraftSlots().getItem(slot);if(source.isEmpty())continue;
            ItemStack remainder;
            if(waterBowl&&source.is(Stews.WATER_BOWL))remainder=new ItemStack(ModItems.FIRED_BOWL);
            else if(PotBrews.pot(source)){
                var content=PotBrews.content(source).spendVinegar();remainder=content.vinegarUses()==0?new ItemStack(ModItems.FIRED_POT):source.copyWithCount(1);if(content.vinegarUses()>0)PotBrews.set(remainder,content);
            }else{var template=source.getItem().getCraftingRemainder();remainder=template==null?ItemStack.EMPTY:template.create();}
            if(remainder.isEmpty())continue;
            boolean inventoryBowl=waterBowl&&source.is(Stews.WATER_BOWL);
            for(int craft=0;craft<crafts;craft++){
                var moving=remainder.copy();if(!inventoryBowl)put(replacements,slot,moving);
                for(int i=9;i<45&&!moving.isEmpty();i++)put(replacements,i,moving);
                if(!inventoryBowl)for(int i=46;i<100&&!moving.isEmpty();i++)put(replacements,i,moving);
                if(!moving.isEmpty())return false;
            }
        }return true;
    }
    private StewRecipes(){}
}
