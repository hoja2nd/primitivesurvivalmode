package dev.primitivesurvival.crafting;

import java.util.*;

/** Game-independent, transactional engine. The server supplies trusted item/tag snapshots. */
public final class CraftingEngine {
    public record Stack(String item, int count, int damage, int maxDamage, int maxCount,
                        Set<String> functions, boolean breakAfterUse, boolean mergeOutput) {
        public Stack {
            functions = Set.copyOf(functions);
            if (count < 0 || maxCount < 1 || count > maxCount || damage < 0 || maxDamage < 0)
                throw new IllegalArgumentException("Invalid stack");
        }
        public Stack count(int value) { return new Stack(item, value, damage, maxDamage, maxCount, functions, breakAfterUse, mergeOutput); }
        public Stack wear(int cost) {
            if (breakAfterUse) return count(count - 1);
            if (cost == 0) return this;
            if (maxDamage == 0) throw new IllegalArgumentException("Non-durable tool has no break rule");
            return damage + cost >= maxDamage ? new Stack(item,count-1,0,maxDamage,maxCount,functions,false,mergeOutput) : new Stack(item,count,damage+cost,maxDamage,maxCount,functions,false,mergeOutput);
        }
    }

    public record Ingredient(Set<String> items, int count, Set<Integer> slots) {
        public Ingredient(Set<String> items,int count){this(items,count,Set.of());}
        public Ingredient {
            items = Set.copyOf(items);
            slots = Set.copyOf(slots);
            if (items.isEmpty() || count < 1 || count > 4096) throw new IllegalArgumentException("Invalid ingredient");
        }
    }
    /** Each alternative is AND; the alternatives themselves are OR. */
    public record Recipe(String id, String category, List<Ingredient> materials,
                         List<Map<String, Integer>> alternatives, String station, Stack result,
                         List<List<Ingredient>> materialOptions) {
        public Recipe(String id, String category, List<Ingredient> materials, List<Map<String, Integer>> alternatives, String station, Stack result) {
            this(id, category, materials, alternatives, station, result, List.of(materials));
        }
        public Recipe {
            materials = List.copyOf(materials);
            materialOptions = materialOptions.stream().map(List::copyOf).toList();
            if (materialOptions.isEmpty() || materialOptions.size() > 8 || materialOptions.stream().anyMatch(m -> m.isEmpty() || m.size() > 16))
                throw new IllegalArgumentException("Invalid material options");
            alternatives = alternatives.stream().map(Map::copyOf).toList();
            if (materials.isEmpty() || materials.size() > 16 || alternatives.isEmpty() || alternatives.size() > 8 || result.count < 1)
                throw new IllegalArgumentException("Invalid recipe: " + id);
            for (var option : alternatives) {
                if (option.size() > 4 || option.values().stream().anyMatch(n -> n < 0 || n > 4096))
                    throw new IllegalArgumentException("Invalid tool requirement");
            }
        }
    }
    public record Result(List<Stack> inventory, int crafted, String reason, Map<String, Integer> tools) {}
    /** Allocation only: used to move materials into the grid without crafting or tool wear. */
    public int[] prepareMaterials(List<Stack> inventory, Recipe recipe, Set<Integer> allowed, Set<Integer> reserved) {
        for (var option : recipe.materialOptions) {
            var amounts = allocate(inventory, option, reserved, allowed);
            if (amounts != null) return amounts;
        }
        return null;
    }
    private record Plan(List<Stack> inventory, Map<String, Integer> tools) {}
    /** Independent tool guidance: does not reserve/consume materials or mutate a stack. */
    public boolean hasTools(List<Stack> inventory,Recipe recipe,Set<Integer> slots){
        return recipe.alternatives.stream().anyMatch(option->option.entrySet().stream().allMatch(requirement->slots.stream().anyMatch(index->{
            var stack=inventory.get(index);return stack.count>0&&stack.functions.contains(requirement.getKey())
                &&(stack.maxDamage==0||stack.damage<stack.maxDamage)&&(requirement.getValue()==0||stack.breakAfterUse||stack.maxDamage>0);
        })));
    }
    /** Materials, tools and output may occupy distinct server-owned containers. */
    public record Scope(Set<Integer> materials, Set<Integer> tools, Set<Integer> outputs) {
        public Scope { materials = Set.copyOf(materials); tools = Set.copyOf(tools); outputs = Set.copyOf(outputs); }
        public static Scope all(int size) {
            Set<Integer> slots = new HashSet<>(); for (int i = 0; i < size; i++) slots.add(i);
            return new Scope(slots, slots, slots);
        }
    }

    public Result craft(List<Stack> original, Recipe recipe, int count, Map<String, Integer> selected, Set<String> stations) {
        return craft(original, recipe, count, selected, stations, Scope.all(original.size()));
    }
    public Result craft(List<Stack> original, Recipe recipe, int count, Map<String, Integer> selected, Set<String> stations, Scope scope) {
        if (count < 1 || count > 64) return new Result(List.copyOf(original), 0, "invalid_batch", Map.of());
        if (!stations.contains(recipe.station)) return new Result(List.copyOf(original), 0, "missing_station", Map.of());
        List<Stack> current = List.copyOf(original);
        Map<String, Integer> used = Map.of();
        int crafted = 0;
        String reason = "ok";
        for (; crafted < count; crafted++) {
            Plan plan = plan(current, recipe, selected, scope);
            if (plan == null) { reason = "missing_materials_tools_or_space"; break; }
            current = plan.inventory;
            used = plan.tools;
        }
        return new Result(List.copyOf(current), crafted, reason, used);
    }

    private Plan plan(List<Stack> inventory, Recipe recipe, Map<String, Integer> selected, Scope scope) {
        int[] budget = {256};
        for (var materials : recipe.materialOptions) {
        if (allocate(inventory, materials, Set.of(), scope.materials) == null) continue;
        var variant = new Recipe(recipe.id, recipe.category, materials, recipe.alternatives, recipe.station, recipe.result);
        for (var option : recipe.alternatives) {
            var roles = new ArrayList<>(option.keySet());
            Collections.sort(roles);
            Plan plan = select(inventory, variant, option, roles, 0, new LinkedHashMap<>(), selected, budget, scope);
            if (plan != null) return plan;
        }
        }
        return null;
    }

    private Plan select(List<Stack> inventory, Recipe recipe, Map<String, Integer> costs, List<String> roles,
                        int at, Map<String, Integer> chosen, Map<String, Integer> selected, int[] budget, Scope scope) {
        if (budget[0] <= 0) return null;
        if (at == roles.size()) {
            budget[0]--;
            List<Stack> result = transact(inventory, recipe, costs, chosen, scope);
            return result == null ? null : new Plan(result, Map.copyOf(chosen));
        }
        String role = roles.get(at);
        Integer explicit = selected.get(role);
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (!scope.tools.contains(slot)) continue;
            if (explicit != null && slot != explicit) continue;
            Stack stack = inventory.get(slot);
            if (stack.count == 0 || !stack.functions.contains(role)) continue;
            if (!stack.breakAfterUse && costs.get(role) > 0 && stack.maxDamage == 0) continue;
            chosen.put(role, slot);
            Plan result = select(inventory, recipe, costs, roles, at + 1, chosen, selected, budget, scope);
            if (result != null) return result;
            chosen.remove(role);
        }
        return null;
    }

    private List<Stack> transact(List<Stack> original, Recipe recipe, Map<String, Integer> costs, Map<String, Integer> tools, Scope scope) {
        List<Stack> next = new ArrayList<>(original);
        Set<Integer> reserved = new HashSet<>(tools.values());
        int[] consumed = allocate(original, recipe.materials, reserved, scope.materials);
        if (consumed == null) return null;
        for (int slot = 0; slot < next.size(); slot++) next.set(slot, next.get(slot).count(next.get(slot).count - consumed[slot]));
        Map<Integer, Integer> wear = new HashMap<>();
        tools.forEach((role, slot) -> wear.merge(slot, costs.get(role), Integer::sum));
        wear.forEach((slot, cost) -> next.set(slot, next.get(slot).wear(cost)));
        int remaining = recipe.result.count;
        for (int slot = 0; slot < next.size() && remaining > 0; slot++) {
            if (!scope.outputs.contains(slot)) continue;
            Stack stack = next.get(slot);
            if (stack.count > 0 && stack.item.equals(recipe.result.item) && stack.mergeOutput && stack.damage == 0) {
                int put = Math.min(stack.maxCount - stack.count, remaining);
                next.set(slot, stack.count(stack.count + put));
                remaining -= put;
            }
        }
        for (int slot = 0; slot < next.size() && remaining > 0; slot++) {
            if (!scope.outputs.contains(slot)) continue;
            if (next.get(slot).count == 0) {
                int put = Math.min(recipe.result.maxCount, remaining);
                next.set(slot, recipe.result.count(put));
                remaining -= put;
            }
        }
        return remaining == 0 ? List.copyOf(next) : null;
    }

    /** A preview keeps the maximum partial allocation, including shortages in repeated cells. */
    static int[] filledAmounts(List<Stack> inventory, List<Ingredient> cells) {
        int[] filled = new int[cells.size()];
        allocate(inventory, cells, Set.of(), Scope.all(inventory.size()).materials(), filled);
        return filled;
    }

    /** Bipartite max flow avoids consuming an ingredient needed by a stricter requirement. */
    private int[] allocate(List<Stack> inventory, List<Ingredient> ingredients, Set<Integer> reserved, Set<Integer> allowed) {
        return allocate(inventory, ingredients, reserved, allowed, null);
    }

    private static int[] allocate(List<Stack> inventory, List<Ingredient> ingredients, Set<Integer> reserved,
                                  Set<Integer> allowed, int[] filled) {
        int slots = inventory.size(), n = slots + ingredients.size() + 2, sink = n - 1;
        int[][] capacity = new int[n][n];
        int required = 0;
        for (int s = 0; s < slots; s++) capacity[0][s + 1] = allowed.contains(s) ? Math.max(0, inventory.get(s).count - (reserved.contains(s) ? 1 : 0)) : 0;
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            int node = slots + 1 + i;
            capacity[node][sink] = ingredient.count;
            required += ingredient.count;
            for (int s = 0; s < slots; s++) if (ingredient.items.contains(inventory.get(s).item)&&(filled == null && ingredient.slots.isEmpty() || ingredient.slots.contains(s))) capacity[s + 1][node] = 4096;
        }
        int total = 0;
        while (total < required) {
            int[] parent = new int[n]; Arrays.fill(parent, -1); parent[0] = 0;
            var queue = new ArrayDeque<Integer>(); queue.add(0);
            while (!queue.isEmpty() && parent[sink] < 0) {
                int node = queue.remove();
                for (int to = 1; to < n; to++) if (parent[to] < 0 && capacity[node][to] > 0) { parent[to] = node; queue.add(to); }
            }
            if (parent[sink] < 0) {
                if (filled == null) return null;
                break;
            }
            int flow = required - total;
            for (int to = sink; to != 0; to = parent[to]) flow = Math.min(flow, capacity[parent[to]][to]);
            for (int to = sink; to != 0; to = parent[to]) { int from = parent[to]; capacity[from][to] -= flow; capacity[to][from] += flow; }
            total += flow;
        }
        if (filled != null) {
            for (int i = 0; i < filled.length; i++) filled[i] = capacity[sink][slots + 1 + i];
        }
        int[] consumed = new int[slots];
        for (int s = 0; s < slots; s++) consumed[s] = capacity[s + 1][0];
        return consumed;
    }
}
