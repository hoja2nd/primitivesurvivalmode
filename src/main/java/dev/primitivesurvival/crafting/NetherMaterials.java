package dev.primitivesurvival.crafting;

import com.google.gson.*;
import java.util.Set;

/** A recipe needs one discovered input per restricted slot, for any one complete layout. */
final class NetherMaterials {
    private static final Set<String> INPUTS = Set.of(
        "minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:ender_pearl", "minecraft:nether_wart",
        "minecraft:netherrack", "minecraft:soul_sand", "minecraft:soul_soil", "minecraft:ancient_debris",
        "minecraft:netherite_scrap", "minecraft:netherite_ingot", "minecraft:nether_quartz_ore",
        "minecraft:nether_gold_ore", "minecraft:ghast_tear", "minecraft:magma_cream", "minecraft:glowstone_dust",
        "minecraft:crimson_stem", "minecraft:stripped_crimson_stem", "minecraft:crimson_hyphae",
        "minecraft:stripped_crimson_hyphae", "minecraft:crimson_planks",
        "minecraft:warped_stem", "minecraft:stripped_warped_stem", "minecraft:warped_hyphae",
        "minecraft:stripped_warped_hyphae", "minecraft:warped_planks");

    // Ordinary infusions remain available. Only the seven-herb recipe needs the complete collection.
    private static final Set<String> HERBS = Set.of("primitive_survival:chili", "primitive_survival:tea_leaves",
        "primitive_survival:coca_leaves", "primitive_survival:ginseng", "primitive_survival:willow_bark",
        "minecraft:shelf_mushroom", "minecraft:nether_wart");

    private static boolean restricted(String id) { return INPUTS.contains(id) || id.startsWith("primitive_survival:netherite_") || id.startsWith("minecraft:netherite_"); }
    static boolean tracked(String id) { return restricted(id) || HERBS.contains(id); }

    private static boolean visible(String id, Set<String> found) {
        return !restricted(id) || found.contains(id);
    }

    private static boolean available(JsonArray materials, Set<String> found) {
        for (var entry : materials) {
            var slot = entry.getAsJsonObject();
            if (slot.has("item") && !visible(slot.get("item").getAsString(), found)) return false;
            if (slot.has("items") && slot.getAsJsonArray("items").asList().stream()
                    .noneMatch(item -> visible(item.getAsString(), found))) return false;
        }
        return true;
    }

    static boolean discovered(JsonObject row, Set<String> found) {
        if (row.has("herbs") && row.getAsJsonArray("herbs").size()==HERBS.size() && !found.containsAll(HERBS)) return false;
        if (available(row.getAsJsonArray("materials"), found)) return true;
        if (row.has("material_options")) for (var option : row.getAsJsonArray("material_options"))
            if (available(option.getAsJsonArray(), found)) return true;
        return false;
    }

    /** Only edit the copy sent to the book. Keep ingredient counts and matching layouts together. */
    static void filter(JsonObject row, Set<String> found) {
        if (row.has("book_requirements")) for (var option : row.getAsJsonArray("book_requirements"))
            filter(option.getAsJsonObject(), found);
        if (row.has("material_options")) {
            var options = row.getAsJsonArray("material_options");
            var layouts = row.getAsJsonArray("layouts");
            for (int i = options.size() - 1; i >= 0; i--) {
                if (available(options.get(i).getAsJsonArray(), found)) continue;
                options.remove(i);
                if (layouts != null) layouts.remove(i + 1);
            }
            if (!available(row.getAsJsonArray("materials"), found)) {
                row.add("materials", options.remove(0));
                if (layouts != null) layouts.remove(0);
            }
            for (var option : options) filterChoices(option.getAsJsonArray(), found);
            if (options.isEmpty()) row.remove("material_options");
        }
        filterChoices(row.getAsJsonArray("materials"), found);
    }

    private static void filterChoices(JsonArray materials, Set<String> found) {
        for (var entry : materials) {
            var slot = entry.getAsJsonObject();
            if (slot.has("tag")) {
                var tag = slot.get("tag").getAsString();
                if (!tag.equals("minecraft:planks") && !tag.equals("minecraft:logs")) continue;
                var single = new JsonArray();
                single.add(slot);
                var ids = RecipeCatalog.materials(single, true).getFirst().items();
                var items = new JsonArray();
                ids.stream().sorted().forEach(items::add);
                slot.remove("tag");
                slot.add("items", items);
            }
            if (slot.has("items")) slot.getAsJsonArray("items").asList().removeIf(id -> !visible(id.getAsString(), found));
        }
    }
}
