package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import java.util.*;

/** Reusable grid materials remain in their actual cells; every heat cycle validates every input. */
public final class RecipeCatalysts {
    private RecipeCatalysts(){}
    public static Set<Integer> indices(JsonObject row){
        if(!row.has("reusable_materials"))return Set.of();
        var result=new HashSet<Integer>();
        for(var value:row.getAsJsonArray("reusable_materials")){
            int index=value.getAsBigDecimal().intValueExact();
            if(index<0||index>=row.getAsJsonArray("materials").size()||!result.add(index))throw new IllegalArgumentException("Invalid reusable ingredient");
        }
        return Set.copyOf(result);
    }
    public static void validate(JsonObject row){
        var indices=indices(row);if(indices.isEmpty())return;
        if(indices.size()==row.getAsJsonArray("materials").size())throw new IllegalArgumentException("At least one ingredient must be consumed");
        if(!row.get("station").getAsString().equals("large_hearth")||!row.has("layouts")||row.has("material_options")||row.has("distillation")||row.has("native_recipe")||row.has("allow_translation")&&row.get("allow_translation").getAsBoolean())
            throw new IllegalArgumentException("Reusable ingredients require a large-hearth layout");
        var ingredients=RecipeCatalog.resolve("primitive_survival:validation",row,false).materials();
        for(int index:indices)if(ingredients.get(index).count()!=1)throw new IllegalArgumentException("One reusable item per recipe");
        if(row.has("shapeless")&&row.get("shapeless").getAsBoolean())for(int index:indices)for(int i=0;i<ingredients.size();i++)if(i!=index&&!Collections.disjoint(ingredients.get(index).items(),ingredients.get(i).items()))throw new IllegalArgumentException("Free-position catalysts must be distinct from other materials");
        var cells=RecipeLayout.cells(row,0,ingredients);
        for(int index:indices)if(cells.stream().filter(cell->cell.ingredient()==index).count()!=1)throw new IllegalArgumentException("Reusable item must occupy one cell");
        if(row.getAsJsonArray("layouts").size()!=1)throw new IllegalArgumentException("Reusable layout must be unambiguous");
    }
    public static int amount(JsonObject row,int ingredient,int count,int batch){return count*(indices(row).contains(ingredient)?1:batch);}
    public static List<CraftingEngine.Ingredient> scale(JsonObject row,List<CraftingEngine.Ingredient> option,int batch){
        var result=new ArrayList<CraftingEngine.Ingredient>();
        for(int i=0;i<option.size();i++){var value=option.get(i);result.add(new CraftingEngine.Ingredient(value.items(),amount(row,i,value.count(),batch)));}
        return List.copyOf(result);
    }
    public static CraftingEngine.Result preserve(JsonObject row,List<CraftingEngine.Stack> before,CraftingEngine.Result result){
        var indices=indices(row);if(indices.isEmpty()||result.crafted()!=1)return result;
        var next=new ArrayList<>(result.inventory());
        if(row.has("shapeless")&&row.get("shapeless").getAsBoolean()){
            var materials=RecipeCatalog.resolve("primitive_survival:retained",row,true).materials();
            for(int index:indices)for(int slot=0;slot<9;slot++)if(materials.get(index).items().contains(before.get(slot).item()))next.set(slot,before.get(slot));
            return new CraftingEngine.Result(List.copyOf(next),result.crafted(),result.reason(),result.tools());
        }
        for(var cell:RecipeLayout.cells(row,0,RecipeCatalog.resolve("primitive_survival:retained",row,true).materials()))if(indices.contains(cell.ingredient()))next.set(cell.slot(),before.get(cell.slot()));
        return new CraftingEngine.Result(List.copyOf(next),result.crafted(),result.reason(),result.tools());
    }
}
