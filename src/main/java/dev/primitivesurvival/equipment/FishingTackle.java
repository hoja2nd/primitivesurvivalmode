package dev.primitivesurvival.equipment;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

public final class FishingTackle {
    public static final int FLOAT = 1;
    public static final int SINKER = 2;
    private static final ResourceKey<LootTable> SHALLOW_FISH = table("shallow");
    private static final ResourceKey<LootTable> WEIGHTED_FISH = table("weighted");

    private FishingTackle() {}

    public interface Cast {
        int primitive$tackle();
        void primitive$tackle(int tackle);
    }

    public static int on(ItemStack stack) {
        return stack.is(Items.FISHING_ROD) ? stack.getOrDefault(ModComponents.FISHING_TACKLE, 0) : 0;
    }

    public static boolean has(int tackle, int part) {
        return (tackle & part) != 0;
    }

    public static int part(JsonObject row) {
        if (row == null || !row.has("operation")) return 0;
        return switch (row.get("operation").getAsString()) {
            case "attach_fishing_tackle" -> FLOAT | SINKER;
            case "attach_fishing_float" -> FLOAT;
            case "attach_fishing_sinker" -> SINKER;
            default -> 0;
        };
    }

    public static boolean validMaterial(JsonObject row, ItemStack stack) {
        return !has(on(stack), part(row));
    }

    public static ItemStack output(int part, Container grid) {
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            var rod = grid.getItem(slot);
            if (!rod.is(Items.FISHING_ROD) || has(on(rod), part)) continue;
            var result = rod.copyWithCount(1);
            result.set(ModComponents.FISHING_TACKLE, on(rod) | part);
            return result;
        }
        return ItemStack.EMPTY;
    }

    public static ResourceKey<LootTable> loot(int tackle) {
        return has(tackle, SINKER) ? WEIGHTED_FISH : SHALLOW_FISH;
    }

    private static ResourceKey<LootTable> table(String id) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("primitive_survival:fishing/" + id));
    }
}
