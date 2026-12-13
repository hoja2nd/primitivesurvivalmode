package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import java.util.*;
import java.util.function.DoubleSupplier;

/** Independent server rolls per completed craft; never used by recipe previews. */
public final class RecipeByproducts {
    public record Entry(String item, int count, double chance) {
        public Entry {
            if (item == null || !item.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || count < 1 || count > 64
                    || !Double.isFinite(chance) || chance < 0 || chance > 1)
                throw new IllegalArgumentException("Invalid recipe byproduct");
        }
    }
    public static List<Entry> read(JsonObject data) {
        if (!data.has("byproducts")) return List.of();
        var rows = data.getAsJsonArray("byproducts");
        if (rows.size() > 16) throw new IllegalArgumentException("Too many recipe byproducts");
        var entries = new ArrayList<Entry>();
        for (var value : rows) {
            var row = value.getAsJsonObject();
            // Exact integer parsing rejects silent truncation of fractional item counts.
            int count = row.get("count").getAsBigDecimal().intValueExact();
            entries.add(new Entry(row.get("item").getAsString(), count, row.get("chance").getAsDouble()));
        }
        return List.copyOf(entries);
    }
    public static Map<String,Integer> roll(List<Entry> entries, int completed, DoubleSupplier random) {
        if (completed < 0 || completed > 64) throw new IllegalArgumentException("Invalid completed craft count");
        var counts = new LinkedHashMap<String,Integer>();
        for (int craft = 0; craft < completed; craft++) for (var entry : entries) {
            if (random.getAsDouble() < entry.chance()) counts.merge(entry.item(), entry.count(), Integer::sum);
        }
        return counts;
    }
    private RecipeByproducts() {}
}
