package dev.primitivesurvival.equipment;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** A permanent, ordered setting. Face order is front, back, wearer's left, wearer's right. */
public final class BraceletGems {
    public static final int CAPACITY = 4;
    public static boolean operation(JsonObject row) {
        return row.has("operation") && row.get("operation").getAsString().equals("bracelet_gems");
    }

    public static List<String> stones(ItemStack stack) {
        return stack.is(ModItems.GOLD_BRACELET) ? stack.getOrDefault(ModComponents.BRACELET_GEMS, List.of()) : List.of();
    }

    public static boolean validMaterial(JsonObject row, ItemStack stack) {
        return !operation(row) || stones(stack).size() < CAPACITY;
    }

    private record Setting(ItemStack output, int[] inputs) {}

    private static Setting plan(Container grid, CraftingEngine.Recipe recipe) {
        var accepted = recipe.materials().get(1).items();
        var added = new ArrayList<String>();
        var inputs = new int[CAPACITY + 1];
        ItemStack source = ItemStack.EMPTY;
        for (int i=0; i<9; i++) {
            var stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(ModItems.GOLD_BRACELET)) {
                if (!source.isEmpty() || stack.getCount()!=1) return null;
                source = stack;
                inputs[0] = i;
                continue;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!accepted.contains(id) || stack.getCount()>CAPACITY-added.size()) return null;
            for (int n=0; n<stack.getCount(); n++) {
                added.add(id);
                inputs[added.size()] = i;
            }
        }
        if (source.isEmpty() || added.isEmpty() || stones(source).size()+added.size()>CAPACITY) return null;
        var ordered = new ArrayList<>(stones(source));
        ordered.addAll(added);
        var output = source.copy();
        output.set(ModComponents.BRACELET_GEMS, List.copyOf(ordered));
        return new Setting(output, Arrays.copyOf(inputs, added.size()+1));
    }

    public static CraftingEngine.Recipe forGrid(Container grid, CraftingEngine.Recipe recipe) {
        return plan(grid,recipe)==null ? null : recipe;
    }

    public static ItemStack output(JsonObject row, Container grid) {
        var plan = plan(grid, RecipeCatalog.resolve("",row,true));
        return plan==null ? ItemStack.EMPTY : plan.output();
    }

    public static String craft(ServerPlayer player, CraftingEngine.Recipe recipe, boolean quickMove) {
        var plan = plan(player.inventoryMenu.getCraftSlots(), recipe);
        if (plan==null) return "wrong_layout";
        return HandCrafting.commitSingleGridResult(player,plan.output(),quickMove,plan.inputs());
    }

    public static void tooltip(List<String> stones, List<Component> lines) {
        var counts = new LinkedHashMap<String,Integer>();
        for (var id : stones) counts.merge(id,1,Integer::sum);
        counts.forEach((id,count) -> {
            var key = net.minecraft.resources.Identifier.tryParse(id);
            if (key == null) return;
            BuiltInRegistries.ITEM.getOptional(key).ifPresent(item -> {
                var line = Component.translatable("primitive.bracelet.gem",item.getDefaultInstance().getHoverName());
                if (count>1) line.append(" x"+count);
                lines.add(line.withColor(0xC8B58A));
            });
        });
    }

    private BraceletGems() {}
}
