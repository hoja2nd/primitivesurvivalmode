package dev.primitivesurvival.crafting;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static dev.primitivesurvival.crafting.CraftingEngine.*;

class CraftingEngineTest {
    private final CraftingEngine engine = new CraftingEngine();
    private Stack stack(String id, int count) { return new Stack(id, count, 0, 0, 64, Set.of(), false, true); }
    private Stack tool(String id, String function, int durability, boolean fragile) {
        return new Stack(id, 1, 0, durability, durability > 0 ? 1 : 64, Set.of(function), fragile, true);
    }
    private Recipe door() {
        return new Recipe("door", "building", List.of(new Ingredient(Set.of("wood"), 6)),
            List.of(Map.of("axe", 1), Map.of("wedge", 1, "hammer", 1)), "hand", stack("door", 1));
    }
    private Result craft(List<Stack> inv, int count) { return engine.craft(inv, door(), count, Map.of(), Set.of("hand")); }
    private int count(Result result, String item) { return result.inventory().stream().filter(s -> s.item().equals(item)).mapToInt(Stack::count).sum(); }

    @Test void axeAlternativeConsumesMaterialsAndWear() {
        var result = craft(List.of(stack("wood", 12), tool("axe", "axe", 100, false), stack("air", 0)), 1);
        assertEquals(1, result.crafted()); assertEquals(6, count(result, "wood")); assertEquals(1, result.inventory().get(1).damage());
    }
    @Test void branchBreaksAfterOneCraftAndStopsBatch() {
        var result = craft(List.of(stack("wood", 12), tool("wedge", "wedge", 20, false), tool("branch", "hammer", 0, true)), 2);
        assertEquals(1, result.crafted()); assertEquals(0, count(result, "branch")); assertEquals(6, count(result, "wood"));
    }
    @Test void andRequiresBothFunctions() {
        var inv = List.of(stack("wood", 6), tool("branch", "hammer", 0, true));
        var result = craft(inv, 1); assertEquals(0, result.crafted()); assertEquals(inv, result.inventory());
    }
    @Test void functionDoesNotDependOnDisplayNameOrItemName() {
        var result = craft(List.of(stack("wood", 6), tool("banana", "axe", 50, false)), 1);
        assertEquals(1, result.crafted());
    }
    @Test void shaleWithoutHammerFunctionFails() {
        assertEquals(0, craft(List.of(stack("wood", 6), tool("wedge", "wedge", 30, false), stack("shale", 1)), 1).crafted());
    }
    @Test void selectedToolIsUsedAndInvalidSlotCannotFallback() {
        var inv = List.of(stack("wood", 6), tool("a", "axe", 40, false), tool("b", "axe", 40, false));
        var result = engine.craft(inv, door(), 1, Map.of("axe", 2), Set.of("hand"));
        assertEquals(0, result.inventory().get(1).damage()); assertEquals(1, result.inventory().get(2).damage());
        assertEquals(0, engine.craft(inv, door(), 1, Map.of("axe", 99), Set.of("hand")).crafted());
    }
    @Test void missingMaterialsDoNotDamageTools() {
        var inv = List.of(stack("wood", 5), tool("axe", "axe", 40, false));
        assertEquals(inv, craft(inv, 1).inventory());
    }
    @Test void fullInventoryRollsBackIncludingWear() {
        var inv = List.of(stack("wood", 64), tool("axe", "axe", 40, false));
        assertEquals(inv, craft(inv, 1).inventory());
    }
    @Test void batchRechecksMaterialsEveryTime() {
        var result = craft(List.of(stack("wood", 13), tool("axe", "axe", 40, false), stack("air", 0)), 64);
        assertEquals(2, result.crafted()); assertEquals(1, count(result, "wood")); assertEquals(2, count(result, "door"));
    }
    @Test void durabilityBreakageStopsBatch() {
        var result = craft(List.of(stack("wood", 12), tool("axe", "axe", 1, false), stack("air", 0)), 2);
        assertEquals(1, result.crafted()); assertEquals(0, count(result, "axe"));
    }
    @Test void facilityIsValidated() {
        var inv = List.of(stack("wood", 6), tool("axe", "axe", 40, false));
        assertEquals("missing_station", engine.craft(inv, door(), 1, Map.of(), Set.of()).reason());
    }
    @Test void materialCannotConsumeReservedTool() {
        var recipe = new Recipe("same", "test", List.of(new Ingredient(Set.of("branch"), 1)), List.of(Map.of("hammer", 1)), "hand", stack("door", 1));
        var inv = List.of(tool("branch", "hammer", 0, true));
        assertEquals(inv, engine.craft(inv, recipe, 1, Map.of(), Set.of("hand")).inventory());
    }
    @Test void overlappingIngredientsHaveValidAllocation() {
        var recipe = new Recipe("mixed", "test", List.of(new Ingredient(Set.of("a", "b"), 1), new Ingredient(Set.of("a"), 1)), List.of(Map.of()), "hand", stack("door", 1));
        var result = engine.craft(List.of(stack("a", 1), stack("b", 1)), recipe, 1, Map.of(), Set.of("hand"));
        assertEquals(1, result.crafted()); assertEquals(0, count(result, "a")); assertEquals(0, count(result, "b"));
    }
    @Test void forgedBatchCountIsRejected() {
        var inv = List.of(stack("wood", 6), tool("axe", "axe", 40, false));
        for (int count : new int[]{-1, 0, 65, Integer.MAX_VALUE}) assertEquals(inv, craft(inv, count).inventory());
    }
    @Test void sameToolWithMultipleFunctionsOnlyBreaksOnce() {
        var multi = new Stack("multi", 1, 0, 20, 1, Set.of("wedge", "hammer"), false, true);
        var result = craft(List.of(stack("wood", 6), multi), 1);
        assertEquals(1, result.crafted()); assertEquals(2, result.inventory().get(1).damage());
    }
    @Test void outputDoesNotMergeIntoCustomComponentStack() {
        var decorated = new Stack("door", 63, 0, 0, 64, Set.of(), false, false);
        var inv = List.of(stack("wood", 64), tool("axe", "axe", 40, false), decorated);
        assertEquals(inv, craft(inv, 1).inventory());
    }
    @Test void separatedContainersNeverConsumeInventoryMaterialsOrGridTools() {
        var recipe = new Recipe("planks", "test", List.of(new Ingredient(Set.of("log"), 1)), List.of(Map.of("axe", 1, "hammer", 1)), "hand", stack("planks", 4));
        var scope = new Scope(Set.of(0), Set.of(1, 2), Set.of(3));
        var inv = List.of(stack("log", 2), tool("axe", "axe", 20, false), tool("hammer", "hammer", 20, false), stack("air", 0));
        var result = engine.craft(inv, recipe, 1, Map.of(), Set.of("hand"), scope);
        assertEquals(1, result.crafted()); assertEquals(1, result.inventory().get(0).count()); assertEquals("planks", result.inventory().get(3).item());
        assertEquals(0, engine.craft(inv, recipe, 1, Map.of(), Set.of("hand"), new Scope(Set.of(3), Set.of(1, 2), Set.of(0))).crafted());
        assertEquals(0, engine.craft(inv, recipe, 1, Map.of(), Set.of("hand"), new Scope(Set.of(0), Set.of(3), Set.of(1, 2))).crafted());
    }
    @Test void zeroWearStoneStrikerRemainsUsableAtLastDurability() {
        var recipe = new Recipe("flakes", "test", List.of(new Ingredient(Set.of("chert"), 1)), List.of(Map.of("stone_hammer", 0)), "hand", stack("flake", 2));
        var stone = new Stack("granite", 1, 31, 32, 1, Set.of("hammer", "stone_hammer"), false, true);
        var result = engine.craft(List.of(stack("chert", 64), stone, stack("air", 0), stack("air", 0)), recipe, 64, Map.of(), Set.of("hand"));
        assertEquals(64, result.crafted()); assertEquals(stone, result.inventory().get(1));
        assertEquals(0, engine.craft(List.of(stack("chert", 1), tool("wood", "hammer", 0, true)), recipe, 1, Map.of(), Set.of("hand")).crafted());
    }
    @Test void materialAlternativesStillRequireNails() {
        var base = List.of(new Ingredient(Set.of("plank"), 6), new Ingredient(Set.of("nail"), 4));
        var logs = List.of(new Ingredient(Set.of("log"), 2), new Ingredient(Set.of("nail"), 4));
        var recipe = new Recipe("door", "test", base, List.of(Map.of()), "hand", stack("door", 1), List.of(base, logs));
        assertEquals(1, engine.craft(List.of(stack("log", 2), stack("nail", 4)), recipe, 1, Map.of(), Set.of("hand")).crafted());
        assertEquals(0, engine.craft(List.of(stack("log", 2), stack("nail", 3)), recipe, 1, Map.of(), Set.of("hand")).crafted());
    }
    @Test void stackedStoneExposesFreshNextStoneOnBreak() {
        var stone = new Stack("granite", 3, 31, 32, 64, Set.of("hammer"), false, true);
        var next = stone.wear(1);
        assertEquals(2, next.count()); assertEquals(0, next.damage());
        assertEquals(1, next.wear(1).damage());
        assertEquals(stone, stone.wear(0));
    }
}
