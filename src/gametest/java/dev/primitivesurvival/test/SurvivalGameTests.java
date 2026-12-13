package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.world.SurfaceResources;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;

public final class SurvivalGameTests {
    private ServerPlayer player(GameTestHelper h) {
        var p = (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        p.getInventory().clearContent(); p.inventoryMenu.getCraftSlots().clearContent(); return p;
    }
    private void check(GameTestHelper h, boolean ok, String message) { h.assertTrue(ok, Component.literal(message)); }
    private void grid(ServerPlayer p, ItemStack... materials) {
        p.inventoryMenu.getCraftSlots().clearContent();
        for (int i = 0; i < materials.length; i++) p.inventoryMenu.getCraftSlots().setItem(i, materials[i]);
    }
    private void tools(ServerPlayer p) {
        p.getInventory().setItem(0, new ItemStack(ModItems.STONE_AXE));
        p.getInventory().setItem(1, new ItemStack(ModItems.GRANITE_PEBBLE));
    }
    private String craft(ServerPlayer p, String id, int count) {
        String status = HandCrafting.select(p, "primitive_survival:" + id);
        return status.isEmpty() ? HandCrafting.craft(p, "primitive_survival:" + id, count, Map.of()) : status;
    }
    private int total(ServerPlayer p, Item item) {
        return p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum() +
            p.inventoryMenu.getInputGridSlots().stream().map(s -> s.getItem()).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum() +
            dev.primitivesurvival.storage.MaterialPouch.get(p).items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    @GameTest public void gridHasNineSlotsAndBookStillChoosesExplicitRecipes(GameTestHelper h) {
        var p = player(h); tools(p); grid(p, new ItemStack(Items.OAK_LOG, 4), new ItemStack(ModItems.METAL_NAIL, 8));
        check(h, p.inventoryMenu.getGridWidth() == 3 && p.inventoryMenu.getGridHeight() == 3 && p.inventoryMenu.getInputGridSlots().size() == 9, "Inventory has a native 3x3 grid");
        check(h, p.inventoryMenu.getResultSlot().getItem().isEmpty(), "Extra items outside the plank pattern prevent manual crafting");
        check(h, !HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of()).startsWith("crafted"), "Invalid manual pattern rejected on server");
        HandCrafting.select(p, "primitive_survival:oak_planks");
        check(h, p.inventoryMenu.getResultSlot().getItem().is(Items.OAK_PLANKS), "Book selects planks");
        HandCrafting.select(p, "primitive_survival:oak_door");
        check(h, p.inventoryMenu.getResultSlot().getItem().is(Items.OAK_DOOR), "Identical grid selects door");
        check(h, !p.inventoryMenu.getResultSlot().mayPickup(p) && p.inventoryMenu.quickMoveStack(p, 0).isEmpty(), "Preview cannot be stolen through vanilla slot clicks");
        check(h, total(p, Items.OAK_LOG) == 4 && total(p, ModItems.METAL_NAIL) == 8, "Selection consumes nothing");
        h.succeed();
    }
    @GameTest public void bookAutoFillsMaterialsAndKeepsToolsInInventory(GameTestHelper h) {
        var p = player(h); tools(p); p.getInventory().setItem(2, new ItemStack(Items.OAK_LOG, 4));
        check(h, HandCrafting.select(p, "primitive_survival:oak_planks").isEmpty(), "Book selection auto fills");
        check(h, p.inventoryMenu.getCraftSlots().getItem(4).is(Items.OAK_LOG) && p.inventoryMenu.getCraftSlots().getItem(4).getCount() == 1, "One recipe of materials moves automatically");
        check(h, total(p, Items.OAK_LOG) == 4 && p.getInventory().getItem(0).is(ModItems.STONE_AXE) && p.getInventory().getItem(0).getDamageValue() == 0, "Selection preserves items and tools");
        p.inventoryMenu.getCraftSlots().clearContent();
        check(h, !HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of()).startsWith("crafted"), "Crafting consumes only server grid contents");
        p.getInventory().clearContent(); grid(p, new ItemStack(Items.OAK_LOG), new ItemStack(ModItems.STONE_AXE), new ItemStack(ModItems.GRANITE_PEBBLE));
        check(h, !HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of()).startsWith("crafted"), "Tools must be in inventory during crafting");
        h.succeed();
    }
    @GameTest public void planksRequireHammerWithStoneOrIronAxe(GameTestHelper h) {
        for (var cutter : new Item[]{ModItems.STONE_AXE, Items.IRON_AXE}) {
            var p = player(h); grid(p, new ItemStack(Items.OAK_LOG, 2)); p.getInventory().setItem(0, new ItemStack(cutter));
            check(h, !craft(p, "oak_planks", 1).startsWith("crafted"), "Cutter alone fails");
            check(h, p.getInventory().getItem(0).getDamageValue() == 0, "Failed craft wears nothing");
            p.getInventory().setItem(1, new ItemStack(ModItems.QUARTZITE_PEBBLE));
            check(h, craft(p, "oak_planks", 1).equals("crafted:1"), "Cutter AND hammer succeed");
            check(h, total(p, Items.OAK_LOG) == 1, "One log consumed");
            check(h, p.getInventory().getItem(0).getDamageValue() == 1 && ToolWear.damage(p.getInventory().getItem(1)) == 1, "Both tools wear for planks");
        }
        h.succeed();
    }
    @GameTest public void doorsConsumeNailsAndAcceptLogsOrPlanks(GameTestHelper h) {
        for (boolean logs : new boolean[]{true, false}) {
            var p = player(h); tools(p);
            grid(p, new ItemStack(logs ? Items.OAK_LOG : Items.OAK_PLANKS, logs ? 4 : 12));
            check(h, !craft(p, "oak_door", 1).startsWith("crafted"), "Door fails without nails");
            p.inventoryMenu.getCraftSlots().setItem(8, new ItemStack(ModItems.METAL_NAIL, 8));
            check(h, craft(p, "oak_door", 1).equals("crafted:1"), "Wood alternative with nails succeeds");
            check(h, total(p, logs ? Items.OAK_LOG : Items.OAK_PLANKS) == (logs ? 2 : 6), "Correct wood count consumed");
            check(h, total(p, ModItems.METAL_NAIL) == 4, "Four nails consumed");
        }
        h.succeed();
    }
    @GameTest public void largeBranchCannotReplaceRealHammer(GameTestHelper h) {
        var p = player(h); grid(p, new ItemStack(Items.OAK_LOG, 4));
        p.getInventory().setItem(0, new ItemStack(ModItems.STONE_AXE));
        var branch=new ItemStack(ModItems.THICK_BRANCH,2);
        p.getInventory().setItem(1,branch);
        check(h,!ToolFunctions.of(branch).contains("hammer")&&!ToolFunctions.fragile(branch),"Large branches have no hammer capability or one-use breakage");
        check(h,!craft(p,"oak_planks",64).startsWith("crafted"),"A branch alone cannot satisfy the hammer requirement");
        check(h,total(p,Items.OAK_LOG)==4&&p.getInventory().getItem(0).getDamageValue()==0,"Rejected crafting consumes no materials or wear");
        var hammer=new ItemStack(ModItems.STONE_HAMMER);
        hammer.setDamageValue(hammer.getMaxDamage()-1);
        p.getInventory().setItem(2,hammer);
        check(h,craft(p,"oak_planks",64).equals("crafted:1"),"A real hammer with one use remaining completes one craft");
        check(h,p.getInventory().getItem(1).is(ModItems.THICK_BRANCH)&&p.getInventory().getItem(1).getCount()==2,"The branches are still in inventory");
        check(h,total(p,Items.OAK_LOG)==3&&p.getInventory().getItem(0).getDamageValue()==1,"Batch stops atomically when the real hammer breaks");
        h.succeed();
    }
    @GameTest public void flakeStrikersAreStoneAndNeverWear(GameTestHelper h) {
        for (var hammer : new Item[]{ModItems.GRANITE_PEBBLE, ModItems.QUARTZITE_PEBBLE, ModItems.THICK_BRANCH, ModItems.IRON_HAMMER}) {
            var p = player(h); grid(p, new ItemStack(ModItems.CHERT_PEBBLE, 4)); p.getInventory().setItem(0, new ItemStack(hammer));
            var stack = p.getInventory().getItem(0); if (ToolWear.stone(stack) || stack.isDamageableItem()) ToolWear.set(stack, 7);
            String result = craft(p, "chert_flakes", 4);
            boolean stone = hammer == ModItems.GRANITE_PEBBLE || hammer == ModItems.QUARTZITE_PEBBLE;
            check(h, result.startsWith("crafted") == stone, "Only stone-material hammers can strike flakes");
            check(h, stone ? ToolWear.damage(p.getInventory().getItem(0)) == 7 : p.inventoryMenu.getCraftSlots().getItem(0).getCount() == 4, "Flake striking never damages stones; invalid tools consume nothing");
        }
        h.succeed();
    }
    @GameTest public void renamedToolsStillWorkAndSmallBranchesCannotMakeHandles(GameTestHelper h) {
        var p = player(h); tools(p); p.getInventory().getItem(0).set(DataComponents.CUSTOM_NAME, Component.literal("Banana"));
        grid(p, new ItemStack(Items.OAK_LOG)); check(h, craft(p, "oak_planks", 1).equals("crafted:1"), "Tool functions ignore display names");
        grid(p, new ItemStack(ModItems.CHERT_FLAKE, 2), new ItemStack(ModItems.SMALL_BRANCH), new ItemStack(ModItems.ROPE));
        check(h, !craft(p, "stone_knife", 1).startsWith("crafted"), "Small branch cannot be a handle");
        check(h, !ToolFunctions.of(new ItemStack(ModItems.SMALL_BRANCH)).contains("hammer"), "Small branch is not a hammer");
        h.succeed();
    }
    @GameTest public void repeatedRequestsAndOccupiedCursorCannotDuplicate(GameTestHelper h) {
        var p = player(h); tools(p); grid(p, new ItemStack(Items.OAK_LOG));
        HandCrafting.select(p, "primitive_survival:oak_planks");
        p.inventoryMenu.setCarried(new ItemStack(Items.DIRT, 64));
        check(h, !HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of(), false).startsWith("crafted"), "Occupied cursor rolls back materials and wear");
        check(h, p.getInventory().getItem(0).getDamageValue() == 0 && p.inventoryMenu.getCraftSlots().getItem(4).getCount() == 1, "Atomic rollback");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        check(h, HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of(), false).equals("crafted:1"), "Normal result click delivers to cursor");
        check(h, p.inventoryMenu.getCarried().is(Items.OAK_PLANKS) && p.inventoryMenu.getCarried().getCount() == 4, "Correct cursor output");
        check(h, !HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of(), false).startsWith("crafted"), "No duplicate without materials");
        check(h, !HandCrafting.craft(p, "primitive_survival:oak_door", 1, Map.of()).startsWith("crafted"), "Cannot forge a different recipe");
        h.succeed();
    }
    @GameTest public void craftingTableAndBareHandLoggingStayDisabled(GameTestHelper h) {
        var p = player(h); var table = new CraftingMenu(1, p.getInventory());
        for (var slot : table.getInputGridSlots()) slot.set(new ItemStack(Items.OAK_PLANKS));
        table.slotsChanged(table.getInputGridSlots().getFirst().container);
        check(h, table.getResultSlot().getItem().isEmpty(), "Table output disabled");
        check(h, h.getLevel().recipeAccess().getRecipes().stream().noneMatch(r -> r.value().getType() == RecipeType.CRAFTING), "Automatic vanilla pattern recipes remain removed");
        check(h, !SurvivalRules.canBreak(p, Blocks.OAK_LOG.defaultBlockState()), "Bare hand logging blocked");
        tools(p); check(h, SurvivalRules.canBreak(p, Blocks.OAK_LOG.defaultBlockState()), "Axe logging retained");
        h.succeed();
    }
    @GameTest public void groundResourcesRequireBreakingInsteadOfRightClick(GameTestHelper h) {
        var p = player(h); var pos = h.absolutePos(new BlockPos(1, 2, 1)); h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        for (var block : new Block[]{SurfaceResources.CHERT, SurfaceResources.SMALL_BRANCH, SurfaceResources.MEDIUM_BRANCH, SurfaceResources.LARGE_BRANCH, SurfaceResources.DRY_PLANT}) {
            h.getLevel().setBlock(pos, block.defaultBlockState(), 3);
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
            h.getLevel().getBlockState(pos).useWithoutItem(h.getLevel(), p, hit);
            check(h, h.getLevel().getBlockState(pos).is(block), "Right click leaves ground resource intact");
            check(h, p.gameMode.destroyBlock(pos), "Bare hand breaking still harvests ground resources");
        }
        for(var item : new Item[]{ModItems.CHERT_PEBBLE, ModItems.SMALL_BRANCH, ModItems.BRANCH, ModItems.THICK_BRANCH, ModItems.PLANT_FIBER})
            check(h, total(p, item) == 0, "No right-click inventory grant: " + item);
        h.succeed();
    }
    @GameTest public void grassAndLeavesNoLongerDropPrimitiveMaterials(GameTestHelper h) {
        var p = player(h); var relative = new BlockPos(1, 2, 1); var pos = h.absolutePos(relative);
        h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        for(var block : new Block[]{Blocks.SHORT_GRASS, Blocks.FERN}) {
            h.getLevel().setBlock(pos, block.defaultBlockState(), 2);
            check(h, p.gameMode.destroyBlock(pos), "Vanilla foliage still breaks");
        }
        h.assertItemEntityCountIs(ModItems.PLANT_FIBER, relative, 3, 0);
        h.assertItemEntityCountIs(ModItems.BRANCH, relative, 3, 0);
        h.assertItemEntityCountIs(ModItems.THICK_BRANCH, relative, 3, 0);
        h.getLevel().setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState(), 2);
        check(h, p.gameMode.destroyBlock(pos), "Vanilla leaves still break");
        h.assertItemEntityCountIs(ModItems.PLANT_FIBER, relative, 3, 0);
        h.assertItemEntityCountIs(ModItems.THICK_BRANCH, relative, 3, 0);
        // Native oak leaves may drop one or two sticks; the existing replacement maps those to branches.
        int branches=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(3)).stream()
            .filter(e->e.getItem().is(ModItems.BRANCH)).mapToInt(e->e.getItem().getCount()).sum();
        check(h,branches<=2,"Only the native zero-to-two stick/branch yield is allowed, with no extra primitive drops");
        h.getLevel().setBlock(pos, SurfaceResources.DRY_PLANT.defaultBlockState(), 2); p.gameMode.destroyBlock(pos);
        h.assertItemEntityCountIs(ModItems.PLANT_FIBER, relative, 3, 2);
        check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3)).stream()
            .filter(e -> e.getItem().is(ModItems.PLANT_FIBER)).mapToInt(e -> e.getItem().getCount()).sum() == 2, "Dry plant drops two fibers in one stack");
        h.succeed();
    }
    @GameTest public void seagrassBareHandsFoodAndNoFiber(GameTestHelper h) {
        var p = player(h); var relative = new BlockPos(1, 2, 1); var pos = h.absolutePos(relative);
        h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        h.getLevel().setBlock(pos, Blocks.SEAGRASS.defaultBlockState(), 2);
        check(h, p.gameMode.destroyBlock(pos), "Seagrass harvests barehanded");
        h.assertItemEntityPresent(Items.SEAGRASS, relative, 3);
        h.assertItemEntityCountIs(ModItems.PLANT_FIBER, relative, 3, 0);
        var food = new ItemStack(Items.SEAGRASS, 2); p.getFoodData().setFoodLevel(10);
        check(h, food.has(DataComponents.FOOD) && food.has(DataComponents.CONSUMABLE), "All seagrass stacks have food components");
        var remaining = food.finishUsingItem(h.getLevel(), p);
        check(h, p.getFoodData().getFoodLevel() == 11 && remaining.getCount() == 1, "Eating seagrass restores hunger and consumes one");
        h.succeed();
    }
    @GameTest public void fuelAndCharcoalAreIndependentAndLargeYieldIsGreater(GameTestHelper h) {
        int medium = 0, large = 0;
        for (var item : new Item[]{ModItems.SMALL_BRANCH, ModItems.BRANCH, ModItems.THICK_BRANCH}) {
            var stack = new ItemStack(item); check(h, stack.has(DataComponents.COOKING_FUEL), "Every branch is fuel");
            var input = new SingleRecipeInput(stack); var recipe = h.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, h.getLevel());
            if (item == ModItems.SMALL_BRANCH) check(h, recipe.isEmpty(), "Small branches cannot make charcoal despite being fuel");
            else {
                check(h, recipe.isPresent() && recipe.get().value().assemble(input).is(Items.CHARCOAL), "Medium/large branch smelting produces charcoal");
                if (item == ModItems.BRANCH) medium = recipe.get().value().assemble(input).getCount();
                else large = recipe.get().value().assemble(input).getCount();
            }
        }
        check(h, large > medium, "Large branch yields more charcoal");
        var smallFuel = (net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant)new ItemStack(ModItems.SMALL_BRANCH).get(DataComponents.COOKING_FUEL).burnTime();
        var mediumFuel = (net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant)new ItemStack(ModItems.BRANCH).get(DataComponents.COOKING_FUEL).burnTime();
        check(h, smallFuel.value() < mediumFuel.value(), "Small branches have lower fuel efficiency");
        h.succeed();
    }
    @GameTest public void tallSeagrassEitherHalfDropsTwoWithoutFiber(GameTestHelper h) {
        var p = player(h);
        for (int i = 0; i < 2; i++) {
            var relative = new BlockPos(1 + i * 5, 2, 1); var pos = h.absolutePos(relative);
            h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 2);
            h.getLevel().setBlock(pos, Blocks.TALL_SEAGRASS.defaultBlockState(), 2);
            h.getLevel().setBlock(pos.above(), Blocks.TALL_SEAGRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            check(h, p.gameMode.destroyBlock(i == 0 ? pos : pos.above()), "Either half harvests barehanded");
            h.assertItemEntityCountIs(Items.SEAGRASS, relative, 2, 2);
            h.assertItemEntityCountIs(ModItems.PLANT_FIBER, relative, 2, 0);
        }
        h.succeed();
    }
    @GameTest public void modRecipesAreUnlockedWithoutSuppliesAndVanillaRecipesRemainDiscoverable(GameTestHelper h) {
        var p = player(h); p.getInventory().clearContent();
        RecipeKnowledge.discover(p);
        check(h, RecipeKnowledge.known(p).contains("primitive_survival:furnace/primitive_survival/medium_branch_charcoal"), "Mod-added native furnace recipes also unlock without supplies");
        var vanilla=RecipeCatalog.all().entrySet().stream().filter(e->e.getValue().has("native_recipe")&&e.getValue().get("native_recipe").getAsString().startsWith("minecraft:")).findFirst().orElseThrow();
        check(h, !RecipeKnowledge.known(p).contains(vanilla.getKey()), "An imported vanilla furnace recipe is not automatically unlocked");
        check(h, RecipeKnowledge.known(p).containsAll(java.util.Set.of("primitive_survival:shield","primitive_survival:bed","primitive_survival:oak_planks","primitive_survival:oak_door")), "Newly added recipes inherit universal visibility");
        check(h, !HandCrafting.select(p,"primitive_survival:oak_planks").equals("locked_recipe"), "Missing supplies do not hide or lock a recipe");
        check(h, !HandCrafting.craft(p,"primitive_survival:oak_planks",1,java.util.Map.of()).startsWith("crafted:"), "Unlocked recipes cannot bypass server material and tool validation");
        check(h, p.inventoryMenu.getResultSlot().getItem().isEmpty()&&p.getInventory().isEmpty(), "Failed crafting creates no free items");
        p.setAttached(RecipeKnowledge.KNOWN,java.util.Set.of("primitive_survival:oak_planks"));
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, p.registryAccess());
        p.saveWithoutId(output);
        var restored = player(h);
        restored.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, restored.registryAccess(), output.buildResult()));
        check(h, RecipeKnowledge.known(restored).contains("primitive_survival:bed")&&!RecipeKnowledge.known(restored).contains(vanilla.getKey()), "Old partial saves expose new mod entries while preserving vanilla discovery");
        check(h, RecipeKnowledge.known(player(h)).contains("primitive_survival:shield"), "New players receive mod-added recipes");
        var nativeRecipe=RecipeCatalog.resolve(vanilla.getKey(),vanilla.getValue(),true);
        for(var ingredient:nativeRecipe.materials())p.getInventory().add(new ItemStack(RecipeCatalog.item(ingredient.items().iterator().next()),ingredient.count()));
        RecipeKnowledge.discover(p);check(h, RecipeKnowledge.known(p).contains(vanilla.getKey()), "Vanilla recipes still become known from their actual supplies");
        h.succeed();
    }
    @GameTest public void autofillRollsBackIfOldGridCannotBeReturned(GameTestHelper h) {
        var p = player(h);
        for(int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        for(int i = 0; i < 54; i++) dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(i, new ItemStack(Items.DIRT, 64));
        tools(p); p.getInventory().setItem(2, new ItemStack(Items.OAK_LOG, 64));
        grid(p, new ItemStack(Items.COBBLESTONE, 64));
        check(h, HandCrafting.select(p, "primitive_survival:oak_planks").equals("return_space"), "No room for previous grid items is reported before preparing the new recipe");
        check(h, p.inventoryMenu.getCraftSlots().getItem(0).is(Items.COBBLESTONE) &&
            p.getInventory().getItem(2).getCount() == 64 && p.getInventory().getItem(0).getDamageValue() == 0, "Autofill failure changes no items or tools");
        h.succeed();
    }
}
