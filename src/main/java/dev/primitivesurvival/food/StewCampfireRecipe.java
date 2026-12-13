package dev.primitivesurvival.food;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public final class StewCampfireRecipe extends CampfireCookingRecipe {
    private static final RecipeSerializer<CampfireCookingRecipe> SERIALIZER = new RecipeSerializer<>(
        cookingMapCodec(StewCampfireRecipe::new), cookingStreamCodec(StewCampfireRecipe::new));

    private StewCampfireRecipe(CommonInfo common, CookingBookInfo book, Ingredient ingredient, ItemStackTemplate result,
                               float experience, int cookingTime) {
        super(common, book, ingredient, result, experience, cookingTime);
    }

    public static void initialize() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.parse("primitive_survival:campfire_stew"), SERIALIZER);
    }

    @Override
    public RecipeSerializer<CampfireCookingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return super.matches(input, level) && Stews.isRaw(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return Stews.heat(input.item());
    }
}
