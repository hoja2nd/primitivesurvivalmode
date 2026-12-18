package dev.primitivesurvival.crafting;

import com.google.gson.*;
import dev.primitivesurvival.painting.*;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Book-only categories and ingredient links; never changes a recipe's crafting rules. */
public final class RecipeBookPresentation {
    public static net.minecraft.world.item.ItemStack ingredientStack(JsonObject row,int slot,String item,int count){
        var rgb = dev.primitivesurvival.painting.PaintRecipes.slotColour(row, slot);
        if (rgb != null && item.equals("primitive_survival:paint")) {
            return dev.primitivesurvival.painting.Paints.stack(dev.primitivesurvival.painting.PaintColour.base(rgb));
        }
        if(item.equals("primitive_survival:paint") && PaintRecipes.operation(row)
                && row.get("operation").getAsString().equals("paint_mix")){
            // The two example pots use the default centre and left material slots.
            return Paints.stack(PaintColour.base(Paints.PIGMENTS.get(slot==4?2:3).rgb()));
        }
        var stack=new net.minecraft.world.item.ItemStack(RecipeCatalog.item(item),count);
        if(item.equals("primitive_survival:filled_pot")&&row.has("pot_slots")&&row.getAsJsonObject("pot_slots").has(Integer.toString(slot))){
            stack=dev.primitivesurvival.brewing.PotBrews.create(row.getAsJsonObject("pot_slots").get(Integer.toString(slot)).getAsString());stack.setCount(count);
        }return stack;
    }
    public static JsonObject displayVariant(JsonObject row,long ticks){
        if(!row.has("book_cycle_layout")||!row.get("book_cycle_layout").getAsBoolean()||!row.has("book_requirements"))return row;
        var variants=row.getAsJsonArray("book_requirements");return variants.get((int)Math.floorMod(ticks/20,variants.size())).getAsJsonObject();
    }
    public static ItemStack resultStack(JsonObject row,long ticks){
        var variant=displayVariant(row,ticks);
        if(PaintRecipes.operation(variant)){
            var preview=new net.minecraft.world.SimpleContainer(9);
            if(variant.get("operation").getAsString().equals("paint_mix")){
                for(int slot:new int[]{4,3})preview.setItem(slot,ingredientStack(variant,slot,"primitive_survival:paint",1));
            }
            return PaintRecipes.output(variant,preview);
        }
        return RecipeCatalog.item(resultItem(row,ticks)).getDefaultInstance();
    }
    public static String resultItem(JsonObject row,long ticks){
        if(!row.has("book_interchangeable")||!row.has("book_requirements"))return row.getAsJsonObject("result").get("item").getAsString();
        var displayed=displayVariant(row,ticks);
        if(displayed.has("book_id"))return displayed.getAsJsonObject("result").get("item").getAsString();
        var choices=row.getAsJsonArray("book_requirements").asList().stream().map(JsonElement::getAsJsonObject).map(option->option.getAsJsonObject("result").get("item").getAsString()).distinct().sorted().toList();return choices.get((int)Math.floorMod(ticks/20,choices.size()));
    }
    public static List<String> ingredientChoices(JsonObject row,int slot){
        var choices=new TreeSet<String>();var variants=new ArrayList<JsonObject>();variants.add(row);
        if(row.has("book_interchangeable")&&row.has("book_requirements"))for(var option:row.getAsJsonArray("book_requirements"))variants.add(option.getAsJsonObject());
        for(var variant:variants){var recipe=RecipeCatalog.resolve("",variant,true);for(var cell:RecipeLayout.cells(variant,0,recipe.materials()))if(cell.slot()==slot)choices.addAll(recipe.materials().get(cell.ingredient()).items());}
        if(dev.primitivesurvival.equipment.HelmetHorns.operation(row)||dev.primitivesurvival.equipment.TrophyFurs.operation(row))choices.removeIf(item->
            dev.primitivesurvival.equipment.HelmetHorns.eligible(RecipeCatalog.item(item).getDefaultInstance())&&
            RecipeCatalog.all().values().stream().noneMatch(recipe->!dev.primitivesurvival.equipment.HelmetHorns.operation(recipe)
                &&!dev.primitivesurvival.equipment.TrophyFurs.operation(recipe)&&recipe.getAsJsonObject("result").get("item").getAsString().equals(item)));
        if(row.has("book_hide_meteoric_helmets"))choices.removeIf(item->
            dev.primitivesurvival.metallurgy.MeteoricFinish.gear(RecipeCatalog.item(item).getDefaultInstance()));
        if(row.has("book_hide_nether_wood"))
            choices.removeIf(id->id.startsWith("minecraft:")&&(id.contains("crimson_")||id.contains("warped_")));
        if (row.has("book_hidden_ingredients")) {
            for (var hidden : row.getAsJsonArray("book_hidden_ingredients")) choices.remove(hidden.getAsString());
        }
        return List.copyOf(choices);
    }
    public static String ingredientItem(JsonObject row,int slot,long ticks){
        var displayed=displayVariant(row,ticks);
        if(displayed!=row&&displayed.has("book_id"))return ingredientItem(displayed,slot,ticks);
        // A wood-family result and its six matching planks must advance together.
        if(row.has("book_linked_variants")&&row.get("book_linked_variants").getAsBoolean()&&row.has("book_requirements")){
            String result=resultItem(row,ticks);var variant=row.getAsJsonArray("book_requirements").asList().stream().map(JsonElement::getAsJsonObject).filter(option->option.getAsJsonObject("result").get("item").getAsString().equals(result)).findFirst().orElseThrow();var choices=ingredientChoices(variant,slot);return choices.get((int)Math.floorMod(ticks/20,choices.size()));
        }
        var choices=ingredientChoices(row,slot);return choices.get((int)Math.floorMod(ticks/20,choices.size()));
    }
    public static final List<String> CATEGORIES=List.of("tools","combat","building","technology","other","cooking");
    public static boolean cooking(JsonObject row){return row.has("book_cooking")&&row.get("book_cooking").getAsBoolean();}
    public static String category(JsonObject row){
        if(cooking(row))return "cooking";
        if(dev.primitivesurvival.combat.Sharpening.operation(row))return "combat";
        String item=row.getAsJsonObject("result").get("item").getAsString().split(":",2)[1];
        if(item.matches(".*(spear|javelin|longsword|bow|arrow|helmet|chestplate|leggings|boots|shield)$")||
            Set.of("atlatl","bola","poison_bowl","scent_masking","stimulant_liquor","restorative_liquor","ultimate_potion","bronze_knife","meteoric_iron_knife").contains(item))return "combat";
        if(item.endsWith("_planks")||item.endsWith("_door")||row.get("category").getAsString().equals("building"))return "building";
        if(item.matches(".*(axe|pickaxe|hammer|knife|shovel)$")||Set.of("whetstone","sand_separator","unfired_sand_separator","lead").contains(item))return "tools";
        if(Set.of("technology","smelting","primitive").contains(row.get("category").getAsString())||
            Set.of("torch","unlit_torch","metal_nail","unfired_coin_mold").contains(item))return "technology";
        return "other";
    }
    /** Link only hand-craftable displayed ingredients, excluding upgrades of the same item. */
    public static Optional<JsonObject> producer(JsonArray rows,JsonObject source,int cell,Set<String> items){
        return producers(rows,source,cell,items).findFirst();
    }
    public static boolean canCraftIngredient(JsonArray rows,JsonObject source,int cell,String item){
        return producers(rows,source,cell,Set.of(item)).anyMatch(row->row.has("available_results")?
            row.getAsJsonArray("available_results").asList().stream().anyMatch(value->value.getAsString().equals(item)):
            row.has("available")&&row.get("available").getAsBoolean()&&row.getAsJsonObject("result").get("item").getAsString().equals(item));
    }
    private static java.util.stream.Stream<JsonObject> producers(JsonArray rows,JsonObject source,int cell,Set<String> items){
        String stage=source.has("pot_slots")&&source.getAsJsonObject("pot_slots").has(Integer.toString(cell))?
            source.getAsJsonObject("pot_slots").get(Integer.toString(cell)).getAsString():"";
        return rows.asList().stream().map(JsonElement::getAsJsonObject).filter(row->{
            if(!row.get("station").getAsString().equals("hand"))return false;
            String output=row.getAsJsonObject("result").get("item").getAsString();
            boolean produces=items.contains(output);
            if(row.has("book_interchangeable")&&row.has("book_requirements"))for(var option:row.getAsJsonArray("book_requirements"))produces|=items.contains(option.getAsJsonObject().getAsJsonObject("result").get("item").getAsString());
            if(row.get("id").equals(source.get("id"))||!produces||row.has("operation"))return false;
            if(output.equals("primitive_survival:filled_pot"))return row.has("pot_stage")&&row.get("pot_stage").getAsString().equals(stage);
            return row.getAsJsonArray("materials").asList().stream().map(JsonElement::getAsJsonObject).noneMatch(m->
                m.has("item")&&m.get("item").getAsString().equals(output)||m.has("items")&&m.getAsJsonArray("items").asList().stream().anyMatch(i->i.getAsString().equals(output)));
        });
    }
}
