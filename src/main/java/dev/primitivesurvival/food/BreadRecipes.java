package dev.primitivesurvival.food;

import com.google.gson.JsonObject;
import dev.primitivesurvival.crafting.CraftingEngine;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;

public final class BreadRecipes {
    public static boolean mix(JsonObject row){return StewRecipes.operation(row,"bread_mix");}
    public static boolean bake(JsonObject row){return StewRecipes.operation(row,"bread_bake");}
    public static boolean dynamic(JsonObject row){return mix(row)||bake(row);}
    private static ItemStack input(Container grid){var slots=grid instanceof FacilityBlockEntity be?be.materials():Set.of(0,1,2,3,4,5,6,7,8);for(int slot:slots)if(grid.getItem(slot).is(Bread.DOUGH))return grid.getItem(slot);return ItemStack.EMPTY;}
    public static boolean validMaterial(JsonObject row,ItemStack stack){return mix(row)?Bread.plain(stack)||Bread.profile(stack)!=null:!bake(row)||stack.is(Bread.DOUGH);}
    public static boolean validInputs(JsonObject row,Container grid){return !bake(row)||!input(grid).isEmpty();}
    public static CraftingEngine.Recipe forGrid(CraftingEngine.Recipe base,Container grid){
        if(!Bread.plain(grid.getItem(4)))return null;var parts=new ArrayList<CraftingEngine.Ingredient>();parts.add(new CraftingEngine.Ingredient(Set.of("primitive_survival:bread_dough"),1,Set.of(4)));
        for(int i=0;i<9;i++)if(i!=4&&!grid.getItem(i).isEmpty()){var s=grid.getItem(i);if(Bread.profile(s)==null)return null;parts.add(new CraftingEngine.Ingredient(Set.of(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()),1,Set.of(i)));}
        return parts.size()<2?null:new CraftingEngine.Recipe(base.id(),base.category(),parts,base.alternatives(),base.station(),base.result());
    }
    public static ItemStack output(JsonObject row,Container grid){if(mix(row)){
        if(!Bread.plain(grid.getItem(4)))return new ItemStack(Bread.DOUGH);int count=0;
        for(int i=0;i<9;i++)if(i!=4&&!grid.getItem(i).isEmpty()){if(Bread.profile(grid.getItem(i))==null)return new ItemStack(Bread.DOUGH);count++;}
        return count==0?new ItemStack(Bread.DOUGH):Bread.mixed(grid);
    }if(bake(row)){var s=input(grid);return s.isEmpty()?new ItemStack(Items.BREAD):Bread.baked(s);}return ItemStack.EMPTY;}
    public static boolean remainders(JsonObject row,ServerPlayer player,int crafts,List<ItemStack> replacements){return !mix(row)&&!StewRecipes.operation(row,"bread_dough")||StewRecipes.returnContainers(player,crafts,replacements,StewRecipes.operation(row,"bread_dough"));}
    private BreadRecipes(){}
}
