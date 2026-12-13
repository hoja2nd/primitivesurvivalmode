package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import java.util.List;

/** One immutable reload snapshot with independent, source-specific reward tables. */
public final class PanningLoot {
    public record Rules(List<RecipeByproducts.Entry> ordinary,List<RecipeByproducts.Entry> red,List<RecipeByproducts.Entry> black){
        public Rules {ordinary=List.copyOf(ordinary);red=List.copyOf(red);black=List.copyOf(black);}
    }
    public static Rules read(JsonObject data){
        var ordinary=RecipeByproducts.read(data);
        var red=ordinary;
        if(data.has("red_sand_byproducts"))red=table(data,"red_sand_byproducts");
        else if(data.has("red_sand_iron_chance")){
            double chance=data.get("red_sand_iron_chance").getAsDouble();
            if(!Double.isFinite(chance)||chance<0||chance>1)throw new IllegalArgumentException("Invalid red-sand iron chance");
            red=ordinary.stream().map(e->e.item().equals("primitive_survival:iron_sand")?new RecipeByproducts.Entry(e.item(),e.count(),chance):e).toList();
        }
        return new Rules(ordinary,red,data.has("black_sand_byproducts")?table(data,"black_sand_byproducts"):ordinary);
    }
    private static List<RecipeByproducts.Entry> table(JsonObject data,String key){var wrapper=new JsonObject();wrapper.add("byproducts",data.getAsJsonArray(key));return RecipeByproducts.read(wrapper);}
}
