package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.combat.PoisonArrows;
import net.minecraft.world.item.ItemStack;

/** Component restrictions follow materials when recipes permit arbitrary placement. */
public final class RecipeInputs {
    private static boolean headwearMaterial(JsonObject row, ItemStack stack) {
        return dev.primitivesurvival.equipment.HelmetHorns.validMaterial(row, stack)
            && dev.primitivesurvival.equipment.TrophyFurs.validMaterial(row, stack);
    }
    public static boolean validMaterial(JsonObject row,ItemStack stack){return FishingTackle.validMaterial(row,stack)&&PoisonArrows.validMaterial(row,stack)&&(!dev.primitivesurvival.food.StewRecipes.operation(row,"make_paint_palette")||!dev.primitivesurvival.records.ClayTablets.is(stack)||!dev.primitivesurvival.records.ClayTablets.written(stack)&&!dev.primitivesurvival.records.ClayTablets.state(stack).fired())&&(!dev.primitivesurvival.food.StewRecipes.operation(row,"verdigris")||!dev.primitivesurvival.brewing.PotBrews.pot(stack)||dev.primitivesurvival.brewing.PotBrews.content(stack).stage().equals("vinegar"))&&dev.primitivesurvival.painting.PaintRecipes.validMaterial(row,stack)&&dev.primitivesurvival.records.ClayTablets.validMaterial(row,stack)&&headwearMaterial(row,stack)&&dev.primitivesurvival.food.StewRecipes.validMaterial(row,stack)&&dev.primitivesurvival.food.BreadRecipes.validMaterial(row,stack)&&dev.primitivesurvival.combat.Sharpening.validMaterial(row,stack)&&dev.primitivesurvival.metallurgy.MeteoricFinish.validMaterial(row,stack)&&dev.primitivesurvival.brewing.BrewingItems.validMaterial(row,stack)&&dev.primitivesurvival.fire.Lanterns.validMaterial(row,stack)&&dev.primitivesurvival.tobacco.Tobacco.validMaterial(row,stack);}
    public static boolean validInput(JsonObject row,int referenceSlot,ItemStack stack){return FishingTackle.validMaterial(row,stack)&&PoisonArrows.validMaterial(row,stack)&&(!dev.primitivesurvival.food.StewRecipes.operation(row,"make_paint_palette")||!dev.primitivesurvival.records.ClayTablets.is(stack)||!dev.primitivesurvival.records.ClayTablets.written(stack)&&!dev.primitivesurvival.records.ClayTablets.state(stack).fired())&&(!dev.primitivesurvival.food.StewRecipes.operation(row,"verdigris")||!dev.primitivesurvival.brewing.PotBrews.pot(stack)||dev.primitivesurvival.brewing.PotBrews.content(stack).stage().equals("vinegar"))&&dev.primitivesurvival.painting.PaintRecipes.validInput(row,referenceSlot,stack)&&dev.primitivesurvival.records.ClayTablets.validMaterial(row,stack)&&headwearMaterial(row,stack)&&dev.primitivesurvival.food.StewRecipes.validMaterial(row,stack)&&dev.primitivesurvival.food.BreadRecipes.validMaterial(row,stack)&&dev.primitivesurvival.combat.Sharpening.validMaterial(row,stack)&&dev.primitivesurvival.metallurgy.MeteoricFinish.validMaterial(row,stack)&&dev.primitivesurvival.brewing.BrewingItems.validInput(row,referenceSlot,stack)&&dev.primitivesurvival.fire.Lanterns.validMaterial(row,stack)&&dev.primitivesurvival.tobacco.Tobacco.validMaterial(row,stack);}
}
