package dev.primitivesurvival.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeMap;create(Lnet/minecraft/core/HolderLookup;)Lnet/minecraft/world/item/crafting/RecipeMap;"), index = 0)
    private HolderLookup<Recipe<?>> primitive$removeGridRecipes(HolderLookup<Recipe<?>> lookup) {
        // Item components are not bound during recipe-map construction; filter the native ID directly.
        var excluded=java.util.Set.of("minecraft:lime_dye_from_smelting","minecraft:glass",
            "minecraft:iron_nugget_from_smelting","minecraft:iron_nugget_from_blasting",
            "minecraft:netherite_scrap","minecraft:netherite_scrap_from_blasting",
            "minecraft:netherite_axe_smithing","minecraft:netherite_pickaxe_smithing",
            "minecraft:netherite_shovel_smithing","minecraft:netherite_hoe_smithing",
            "minecraft:netherite_sword_smithing","minecraft:netherite_spear_smithing");
        var removed=lookup.listElements().filter(holder->excluded.contains(holder.key().identifier().toString()))
            .map(holder->holder.value()).collect(java.util.stream.Collectors.toSet());
        return ((HolderLookup.RegistryLookup<Recipe<?>>)lookup).filterElements(recipe -> recipe.getType()!=RecipeType.CRAFTING&&!removed.contains(recipe));
    }
}
