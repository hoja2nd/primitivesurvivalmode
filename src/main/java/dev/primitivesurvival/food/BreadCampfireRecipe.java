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

/** Keeps the dough's ingredients and effects when a native campfire finishes cooking it. */
public final class BreadCampfireRecipe extends CampfireCookingRecipe {
    private static final RecipeSerializer<CampfireCookingRecipe> SERIALIZER = new RecipeSerializer<>(
        cookingMapCodec(BreadCampfireRecipe::new), cookingStreamCodec(BreadCampfireRecipe::new));

    private BreadCampfireRecipe(CommonInfo common, CookingBookInfo book, Ingredient ingredient, ItemStackTemplate result,
                                float experience, int cookingTime) {
        super(common, book, ingredient, result, experience, cookingTime);
    }

    public static void initialize() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.parse("primitive_survival:campfire_bread"), SERIALIZER);
    }

    @Override
    public RecipeSerializer<CampfireCookingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return Bread.baked(input.item());
    }
}
