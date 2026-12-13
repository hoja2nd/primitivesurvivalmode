package dev.primitivesurvival.painting;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.crafting.CraftingEngine;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** One binder + one raw pigment; subsequent recipes combine finished paints only. */
public final class PaintRecipes {
    public static boolean operation(JsonObject row){return row!=null&&row.has("operation")&&row.get("operation").getAsString().startsWith("paint_");}
    public static boolean validMaterial(JsonObject row,ItemStack stack){
        if (row != null && row.has("paint_slots") && stack.is(Paints.PAINT)) {
            var paint = Paints.colour(stack);
            return paint != null && row.getAsJsonObject("paint_slots").asMap().values().stream()
                .anyMatch(rgb -> rgb.getAsInt() == paint.rgb());
        }
        if(!operation(row))return true;
        return row.get("operation").getAsString().equals("paint_mix")?Paints.colour(stack)!=null:stack.is(ModItems.ANIMAL_FAT)||Paints.pigment(stack)!=null;
    }
    public static boolean validInput(JsonObject row, int slot, ItemStack stack) {
        var rgb = slotColour(row, slot);
        if (rgb == null) return validMaterial(row, stack);
        var paint = Paints.colour(stack);
        return paint != null && paint.rgb() == rgb;
    }

    public static Integer slotColour(JsonObject row, int slot) {
        if (row == null || !row.has("paint_slots")) return null;
        var value = row.getAsJsonObject("paint_slots").get(Integer.toString(slot));
        return value == null ? null : value.getAsInt();
    }
    public static CraftingEngine.Recipe forGrid(JsonObject row,CraftingEngine.Recipe base,Container grid){
        boolean mix=row.get("operation").getAsString().equals("paint_mix");int fat=0,pigment=0,total=0;
        var parts=new ArrayList<CraftingEngine.Ingredient>();
        for(int i=0;i<9;i++){var s=grid.getItem(i);if(s.isEmpty())continue;
            if(mix){var p=Paints.colour(s);if(p==null)return null;total+=p.remaining();}
            else if(s.is(ModItems.ANIMAL_FAT))fat++;else if(Paints.pigment(s)!=null)pigment++;else return null;
            parts.add(new CraftingEngine.Ingredient(Set.of(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()),1,Set.of(i)));
        }
        if(mix?(parts.size()<2||total>PaintColour.MAX):(fat!=1||pigment!=1))return null;
        return new CraftingEngine.Recipe(base.id(),base.category(),parts,base.alternatives(),base.station(),base.result());
    }
    public static ItemStack output(JsonObject row,Container grid){
        if(!operation(row))return ItemStack.EMPTY;
        var colours=new ArrayList<PaintColour>();
        for(int i=0;i<9;i++){var s=grid.getItem(i);if(row.get("operation").getAsString().equals("paint_mix")){var p=Paints.colour(s);if(p!=null)colours.add(p);}else{var p=Paints.pigment(s);if(p!=null)colours.add(PaintColour.base(p.rgb()));}}
        if(colours.isEmpty()){if(row.get("operation").getAsString().equals("paint_base")){var material=row.getAsJsonArray("materials").get(1).getAsJsonObject().get("item").getAsString();for(var p:Paints.PIGMENTS)if(p.item().equals(material))return Paints.stack(PaintColour.base(p.rgb()));}return new ItemStack(Paints.PAINT);}
        try{return Paints.stack(colours.size()==1?colours.getFirst():PaintColour.mix(colours));}catch(IllegalArgumentException e){return ItemStack.EMPTY;}
    }
    private PaintRecipes(){}
}
