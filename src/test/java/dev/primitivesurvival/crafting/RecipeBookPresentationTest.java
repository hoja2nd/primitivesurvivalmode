package dev.primitivesurvival.crafting;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecipeBookPresentationTest {
    @Test void greenMaterialDotUsesActualAvailableResultAndSkipsUnusableProducers()throws Exception{
        var source=recipe("bow_drill");var group=recipe("oak_planks");group.addProperty("book_interchangeable",true);var variants=new JsonArray();variants.add(recipe("pine_planks"));group.add("book_requirements",variants);
        group.addProperty("available",true);var available=new JsonArray();available.add("primitive_survival:pine_planks");group.add("available_results",available);var rows=new JsonArray();rows.add(group);
        assertFalse(RecipeBookPresentation.canCraftIngredient(rows,source,6,"minecraft:oak_planks"));
        assertTrue(RecipeBookPresentation.canCraftIngredient(rows,source,6,"primitive_survival:pine_planks"));
        available.asList().clear();assertFalse(RecipeBookPresentation.canCraftIngredient(rows,source,6,"primitive_survival:pine_planks"));
        var rope=recipe("rope");rope.addProperty("available",false);rows.add(rope);assertFalse(RecipeBookPresentation.canCraftIngredient(rows,source,5,"primitive_survival:rope"));
        var other=rope.deepCopy();other.addProperty("id","test:other_rope");other.addProperty("available",true);rows.add(other);assertTrue(RecipeBookPresentation.canCraftIngredient(rows,source,5,"primitive_survival:rope"));
        other.addProperty("station","large_hearth");assertFalse(RecipeBookPresentation.canCraftIngredient(rows,source,5,"primitive_survival:rope"));
        other.addProperty("station","hand");other.addProperty("operation","upgrade");assertFalse(RecipeBookPresentation.canCraftIngredient(rows,source,5,"primitive_survival:rope"));
    }
    private static JsonObject recipe(String id)throws Exception{
        var row=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/primitive_survival/hand_recipes/"+id+".json"))).getAsJsonObject();row.addProperty("id","primitive_survival:"+id);return row;
    }
    @Test void allRecipesUseFiveTabsWithWeaponsPotionsAndBuildingMaterialsInTheirExpectedPlaces()throws Exception{
        for(String id:List.of("stone_spear","archery/stone_arrow","archery/longbow","bola","shield","brewing/ultimate","brewing/infuse_chili","bronze_helmet"))assertEquals("combat",RecipeBookPresentation.category(recipe(id)),id);
        for(String id:List.of("stone_axe","stone_knife","iron_hammer","whetstone"))assertEquals("tools",RecipeBookPresentation.category(recipe(id)),id);
        for(String id:List.of("pine_planks","chest","bed"))assertEquals("building",RecipeBookPresentation.category(recipe(id)),id);
        assertEquals("technology",RecipeBookPresentation.category(recipe("large_hearth")));assertEquals("other",RecipeBookPresentation.category(recipe("rope")));
        var cooking=recipe("food/stew_cook");cooking.addProperty("book_cooking",true);assertEquals("cooking",RecipeBookPresentation.category(cooking));
        try(var files=Files.walk(Path.of("src/main/resources/data/primitive_survival/hand_recipes"))){for(var file:files.filter(p->p.toString().endsWith(".json")).toList())assertTrue(RecipeBookPresentation.CATEGORIES.contains(RecipeBookPresentation.category(JsonParser.parseString(Files.readString(file)).getAsJsonObject())));}
    }
    @Test void ingredientNavigationOnlyUsesHandRecipesAndDoesNotChooseSelfUpgradesOrIncorrectPotContents()throws Exception{
        var rows=new JsonArray();for(String id:List.of("sharpening/minecraft/iron_axe","forged_iron_axe","iron_axe_head","refine_bloom","refine_iron_pieces","brewing/prepare_beer_pot"))rows.add(recipe(id));
        var axe=RecipeBookPresentation.producer(rows,recipe("stone_axe"),0,Set.of("minecraft:iron_axe")).orElseThrow();assertEquals("primitive_survival:forged_iron_axe",axe.get("id").getAsString());
        assertTrue(RecipeBookPresentation.producer(rows,axe,0,Set.of("primitive_survival:iron_axe_head")).isEmpty());
        assertTrue(RecipeBookPresentation.producer(rows,axe,0,Set.of("minecraft:iron_ingot")).isEmpty());
        assertTrue(RecipeBookPresentation.producer(rows,recipe("brewing/prepare_beer_pot"),4,Set.of("primitive_survival:filled_pot")).isEmpty());
    }
    @Test void ingredientNavigationCanRecurseAndSkipsNonHandAlternativesEvenIfTheyComeFirst()throws Exception{
        var rows=new JsonArray();var heated=recipe("stone_spear");heated.addProperty("id","test:heated_spear");heated.addProperty("station","large_hearth");rows.add(heated);
        for(String id:List.of("stone_spear","rope"))rows.add(recipe(id));
        var spear=RecipeBookPresentation.producer(rows,recipe("wooden_javelin"),2,Set.of("primitive_survival:stone_spear")).orElseThrow();
        assertEquals("primitive_survival:stone_spear",spear.get("id").getAsString());
        assertEquals("primitive_survival:rope",RecipeBookPresentation.producer(rows,spear,2,Set.of("primitive_survival:rope")).orElseThrow().get("id").getAsString());
        assertTrue(RecipeBookPresentation.producer(rows,recipe("rope"),4,Set.of("primitive_survival:plant_fiber")).isEmpty());
    }
}
