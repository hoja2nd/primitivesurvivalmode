package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.*;
import dev.primitivesurvival.furnace.*;
import dev.primitivesurvival.world.SurfaceResources;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.inventory.ContainerInput;

public final class ExpansionGameTests {
    private ServerPlayer player(GameTestHelper h) { return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL); }
    private void check(GameTestHelper h, boolean value, String message) { h.assertTrue(value, Component.literal(message)); }
    private int count(ServerPlayer p, Item item) {
        return MaterialPouch.get(p).items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum() +
            p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    @GameTest public void dryPlantsRejectStoneAndTestHungerStaysOneIconMissing(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(1,2,1));
        for(var block : new Block[]{Blocks.STONE, Blocks.GRANITE, Blocks.GRAVEL}) {
            h.getLevel().setBlock(pos.below(), block.defaultBlockState(), 3);
            check(h, !SurfaceResources.DRY_PLANT.defaultBlockState().canSurvive(h.getLevel(), pos), "Dry plants reject stone/gravel");
        }
        h.getLevel().setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        check(h, SurfaceResources.DRY_PLANT.defaultBlockState().canSurvive(h.getLevel(), pos), "Dry plants survive grass soil");
        var p = player(h); p.getFoodData().setFoodLevel(4); TestingRules.hunger(p);
        check(h, p.getFoodData().getFoodLevel() == 18, "One hunger icon missing");
        var food = new ItemStack(ModItems.SUNFLOWER_SEEDS, 2); food.finishUsingItem(h.getLevel(), p); TestingRules.hunger(p);
        check(h, p.getFoodData().getFoodLevel() == 18 && food.getCount() == 1, "Seeds edible and test hunger remains 18");
        h.succeed();
    }
    @GameTest public void sunflowerEitherHalfOnlyDropsSeedsAndWeedsNeverDropWheat(GameTestHelper h) {
        var p = player(h);
        for(int i = 0; i < 2; i++) {
            var pos = h.absolutePos(new BlockPos(1 + i*5,2,1));
            h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 2);
            h.getLevel().setBlock(pos, Blocks.SUNFLOWER.defaultBlockState(), 2);
            h.getLevel().setBlock(pos.above(), Blocks.SUNFLOWER.defaultBlockState().setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            check(h, p.gameMode.destroyBlock(i == 0 ? pos : pos.above()), "Sunflower breaks");
            var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2));
            check(h, drops.stream().allMatch(e -> e.getItem().is(ModItems.SUNFLOWER_SEEDS)) &&
                drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "Only two edible sunflower seeds from either half");
        }
        for(var block : new Block[]{Blocks.SHORT_GRASS, Blocks.FERN}) {
            var pos = h.absolutePos(new BlockPos(1,2,6)); h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 2);
            for(int i = 0; i < 64; i++) { h.getLevel().setBlock(pos, block.defaultBlockState(), 2); p.gameMode.destroyBlock(pos); }
            check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2)).stream().noneMatch(e -> e.getItem().is(Items.WHEAT_SEEDS)), "No weed wheat seeds");
        }
        h.succeed();
    }
    @GameTest public void pouchPickupCraftingAndPersistenceAreServerOwned(GameTestHelper h) {
        var p = player(h);
        p.getInventory().add(new ItemStack(Items.OAK_LOG, 4));
        p.getInventory().add(new ItemStack(ModItems.STONE_AXE));
        p.getInventory().add(new ItemStack(ModItems.GRANITE_PEBBLE, 3));
        check(h, MaterialPouch.get(p).isEmpty() && !p.getInventory().isEmpty(), "Pickups use the ordinary inventory by default");
        for(int i = 0; i < 3; i++) { MaterialPouch.get(p).setItem(i, p.getInventory().getItem(i)); p.getInventory().setItem(i, ItemStack.EMPTY); }
        check(h, HandCrafting.select(p, "primitive_survival:oak_planks").isEmpty(), "Book reads materials and tools from pouch");
        check(h, HandCrafting.select(p, "primitive_survival:oak_planks").isEmpty(), "Repeat selects second batch");
        check(h, p.inventoryMenu.getCraftSlots().getItem(4).getCount() == 2, "Repeated recipe click stacks two logs");
        check(h, HandCrafting.craft(p, "primitive_survival:oak_planks", 64, Map.of()).equals("crafted:2"), "Batch crafts queued materials");
        check(h, count(p, Items.OAK_PLANKS) == 8 && count(p, Items.OAK_LOG) == 2, "Exact batch material consumption");
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, p.registryAccess());
        p.saveWithoutId(output); var restored = player(h);
        restored.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, restored.registryAccess(), output.buildResult()));
        check(h, MaterialPouch.get(restored).items.stream().anyMatch(s -> s.is(ModItems.GRANITE_PEBBLE) && s.getCount() == 3 && ToolWear.damage(s) == 2), "Pouch and stone wear persist");
        check(h, MaterialPouch.get(player(h)).isEmpty(), "Pouches isolated per player");
        h.succeed();
    }
    @GameTest public void pickupTopsUpOnlyMatchingPouchStacksBeforeInventory(GameTestHelper h) {
        var p = player(h);
        var pouch = MaterialPouch.get(p);
        pouch.setItem(0, new ItemStack(Items.OAK_LOG, 62));
        pouch.setItem(53, new ItemStack(Items.OAK_LOG, 60));
        p.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 5));
        var logs = pickup(h, p, new ItemStack(Items.OAK_LOG, 10));
        check(h, logs.isRemoved() && pouch.getItem(0).getCount() == 64 && pouch.getItem(53).getCount() == 64, "Real pickup tops up both pouch pages");
        check(h, p.getInventory().getItem(0).getCount() == 9 && pouch.getItem(1).isEmpty(), "Only overflow reaches an already matching inventory slot");

        var named = new ItemStack(Items.OAK_LOG, 2);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Named log"));
        pouch.setItem(0, new ItemStack(Items.OAK_LOG, 4));
        check(h, pickup(h, p, named).isRemoved() && pouch.getItem(0).getCount() == 4 && pouch.getItem(1).isEmpty(), "A different component set does not merge or occupy a new pouch slot");
        check(h, p.getInventory().contains(stack -> stack.has(DataComponents.CUSTOM_NAME) && stack.getCount() == 2), "Custom name and quantity reach the ordinary inventory");
        var indexed = new ItemStack(Items.OAK_LOG, 1);
        check(h, p.getInventory().add(8, indexed) && p.getInventory().getItem(8).is(Items.OAK_LOG) && pouch.getItem(0).getCount() == 4, "Explicit inventory slot moves keep their destination");

        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        pouch.setItem(2, new ItemStack(ModItems.THICK_BRANCH, 15));
        var branchDrop = pickup(h, p, new ItemStack(ModItems.THICK_BRANCH, 4));
        check(h, pouch.getItem(2).getCount() == 16 && !branchDrop.isRemoved() && branchDrop.getItem().getCount() == 3, "A partial pickup respects the 16-stack cap and leaves the remainder on the ground");
        branchDrop.playerTouch(p);
        check(h, branchDrop.getItem().getCount() == 3 && pouch.getItem(3).isEmpty(), "Retry with no space cannot consume or duplicate the remainder");
        p.getInventory().setItem(8, ItemStack.EMPTY);
        branchDrop.playerTouch(p);
        check(h, branchDrop.isRemoved() && p.getInventory().getItem(8).is(ModItems.THICK_BRANCH) && p.getInventory().getItem(8).getCount() == 3, "Free inventory space collects the exact remainder");
        h.succeed();
    }

    private static ItemEntity pickup(GameTestHelper h, ServerPlayer player, ItemStack stack) {
        var drop = new ItemEntity(h.getLevel(), player.getX(), player.getY(), player.getZ(), stack);
        drop.setNoPickUpDelay();
        drop.playerTouch(player);
        return drop;
    }
    @GameTest public void stoneStacksBreakOneAndBrokenToolsMakeSharedFuel(GameTestHelper h) {
        var p = player(h); var pouch = MaterialPouch.get(p);
        pouch.setItem(0, new ItemStack(ModItems.GRANITE_PEBBLE, 3)); ToolWear.set(pouch.getItem(0), 31);
        pouch.setItem(1, new ItemStack(ModItems.STONE_AXE)); pouch.setItem(2, new ItemStack(Items.OAK_LOG, 2));
        HandCrafting.select(p, "primitive_survival:oak_planks");
        check(h, HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of()).equals("crafted:1"), "Last stone durability crafts");
        check(h, pouch.getItem(0).getCount() == 2 && ToolWear.damage(pouch.getItem(0)) == 0, "Only one stone exhausted and next is fresh");
        check(h, count(p, ModItems.KINDLING) == 0, "Bare stone contains no wooden remains");
        var axe = pouch.getItem(1); axe.setDamageValue(axe.getMaxDamage() - 1);
        HandCrafting.select(p, "primitive_survival:oak_planks"); HandCrafting.craft(p, "primitive_survival:oak_planks", 1, Map.of());
        check(h, count(p, ModItems.KINDLING) == 1, "Only the axe's wooden handle becomes kindling");
        var partial = new ItemStack(ModItems.QUARTZITE_PEBBLE, 4); ToolWear.set(partial, 7);
        var split = partial.split(1);
        check(h, ToolWear.damage(split) == 7 && ToolWear.damage(partial) == 0 && partial.getCount() == 3, "Split preserves one active stone wear");
        h.succeed();
    }
    @GameTest public void bowDrillMakesExactlyThreeEmbersThenKindling(GameTestHelper h) {
        var p = player(h); var pouch = MaterialPouch.get(p);
        pouch.setItem(0, new ItemStack(ModItems.BOW_DRILL)); pouch.setItem(1, new ItemStack(ModItems.PLANT_FIBER, 3));
        for(int i = 0; i < 3; i++) HandCrafting.select(p, "primitive_survival:ember");
        check(h, HandCrafting.craft(p, "primitive_survival:ember", 64, Map.of()).equals("crafted:3"), "Three queued embers");
        check(h, count(p, ModItems.BOW_DRILL) == 0 && count(p, ModItems.KINDLING) == 1 && count(p, ModItems.EMBER) == 3, "Drill becomes shared kindling after third use");
        check(h, p.getInventory().getNonEquipmentItems().stream().filter(Embers::is).count() == 3 && p.getInventory().getNonEquipmentItems().stream().filter(Embers::is).allMatch(s -> s.getCount() == 1 && s.getMaxStackSize() == 1), "Embers never stack and occupy three separate ordinary slots");
        var ember = p.getInventory().getNonEquipmentItems().stream().filter(Embers::is).findFirst().orElseThrow();
        check(h, ember.get(ModComponents.EMBER_DEADLINE) == h.getLevel().getGameTime() + 400, "20 seconds at 20 ticks per second");
        ember.set(ModComponents.EMBER_DEADLINE, h.getLevel().getGameTime() + 1); Embers.tick(ember, h.getLevel());
        check(h, ember.getDamageValue() == 399, "Ember wears with remaining time");
        ember.set(ModComponents.EMBER_DEADLINE, h.getLevel().getGameTime()); Embers.tick(ember, h.getLevel());
        check(h, ember.isEmpty(), "Expired ember disappears without kindling");
        h.succeed();
    }
    @GameTest public void ironSandNeedsShallowWaterAndSeparatorTool(GameTestHelper h) {
        var p = player(h); var pouch = MaterialPouch.get(p);
        pouch.setItem(0, new ItemStack(Items.SAND, 2)); pouch.setItem(1, new ItemStack(ModItems.SAND_SEPARATOR));
        var pan=pouch.removeItemNoUpdate(1);p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,pan);
        check(h,ModItems.SAND_SEPARATOR.use(h.getLevel(),p,net.minecraft.world.InteractionHand.OFF_HAND)==net.minecraft.world.InteractionResult.FAIL,"Land separation denied");
        var pos = h.absolutePos(new BlockPos(1,2,1));
        h.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 2);
        h.getLevel().setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        h.getLevel().setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
        p.setPos(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5); p.baseTick(); p.baseTick();
        check(h, p.isInWater() && !p.isUnderWater(), "Regression player stands in shallow water");
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,net.minecraft.world.InteractionHand.OFF_HAND);PanningRevisionGameTests.useTicks(p,40);
        check(h,count(p,Items.SAND)==1&&pan.getDamageValue()==1,"Timed shallow-water action consumes one sand and wears the held pan");
        h.getLevel().setBlock(pos.above(),Blocks.WATER.defaultBlockState(),2);p.baseTick();p.baseTick();
        check(h,p.isUnderWater()&&ModItems.SAND_SEPARATOR.use(h.getLevel(),p,net.minecraft.world.InteractionHand.OFF_HAND)==net.minecraft.world.InteractionResult.FAIL,"Submerged head denied");
        check(h,pan.getDamageValue()==1&&count(p,Items.SAND)==1,"Failed context consumes nothing");
        h.succeed();
    }
    @GameTest public void expandedFurnacePreservesSavedSlotsAndRecipe(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(1,2,1)); h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
        var furnace = (FurnaceBlockEntity)h.getLevel().getBlockEntity(pos);
        furnace.setItem(0, new ItemStack(Items.CLAY_BALL, 4)); furnace.setItem(2, new ItemStack(Items.BRICK, 3));
        furnace.setItem(1, new ItemStack(Items.COAL, 5)); furnace.setItem(11, new ItemStack(ModItems.THICK_BRANCH, 7));
        ((FurnaceAccess)furnace).primitive$recipe("primitive_survival:furnace/minecraft/brick");
        var saved = furnace.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored = new FurnaceBlockEntity(pos, furnace.getBlockState());
        restored.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess(), saved));
        check(h, restored.getContainerSize() == 12 && restored.getItem(11).getCount() == 7 && restored.getItem(1).getCount() == 5 && restored.getItem(2).getCount() == 3, "All expanded slots survive save/load");
        check(h, ((FurnaceAccess)restored).primitive$recipe().endsWith("/brick"), "Selected furnace recipe persists");
        h.succeed();
    }
    @GameTest public void nativeToolBreaksBecomeKindlingAndPouchFollowsDeathRules(GameTestHelper h) {
        var p = player(h); p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(1,2,1))));
        var axe = new ItemStack(ModItems.STONE_AXE); axe.setDamageValue(axe.getMaxDamage() - 1);
        axe.hurtAndBreak(1, h.getLevel(), p, ignored -> {});
        check(h, axe.isEmpty() && count(p, ModItems.KINDLING) == 1, "World tool break returns shared kindling");
        var rod = new ItemStack(Items.FISHING_ROD); rod.setDamageValue(rod.getMaxDamage() - 1); rod.hurtAndBreak(1, h.getLevel(), p, ignored -> {});
        check(h, rod.isEmpty() && count(p, ModItems.KINDLING) == 2, "Other vanilla tools share stackable kindling");
        var armor = new ItemStack(Items.LEATHER_HELMET); armor.setDamageValue(armor.getMaxDamage() - 1);
        armor.hurtAndBreak(1, h.getLevel(), p, ignored -> {});
        check(h, count(p, ModItems.KINDLING) == 2, "Unrelated armor behavior preserved");
        var rules = h.getLevel().getGameRules(); var key = net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY;
        boolean original = rules.get(key);
        try {
            rules.set(key, false, h.getLevel().getServer());
            MaterialPouch.get(p).setItem(1, new ItemStack(Items.OAK_LOG, 3)); MaterialPouch.dropOnDeath(p, h.getLevel());
            check(h, MaterialPouch.get(p).isEmpty(), "Normal death drops the pouch rather than granting keep-inventory");
            check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(3)).stream()
                .anyMatch(e -> e.getItem().is(Items.OAK_LOG) && e.getItem().getCount() == 3), "Pouch materials really drop into the world");
            rules.set(key, true, h.getLevel().getServer());
            var retained = player(h); MaterialPouch.get(retained).setItem(0, new ItemStack(Items.OAK_LOG, 3)); MaterialPouch.dropOnDeath(retained, h.getLevel());
            check(h, count(retained, Items.OAK_LOG) == 3, "Keep-inventory also retains pouch items");
        } finally { rules.set(key, original, h.getLevel().getServer()); }
        h.succeed();
    }
    @GameTest public void pouchTabsManuallyFillAndBurnMixedFuelSlots(GameTestHelper h) {
        var p = player(h); var pos = h.absolutePos(new BlockPos(1,2,1)); p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
        var furnace = (FurnaceBlockEntity)h.getLevel().getBlockEntity(pos); var menu = new PrimitiveFurnaceMenu(1, p.getInventory(), furnace);
        var bag = MaterialPouch.get(p);
        Item[] fuels = {ModItems.KINDLING, ModItems.SMALL_BRANCH, ModItems.BRANCH, ModItems.THICK_BRANCH, Items.STICK, Items.OAK_PLANKS, Items.BIRCH_PLANKS, Items.COAL, Items.CHARCOAL, Items.OAK_LOG};
        for(int i = 0; i < fuels.length; i++) bag.setItem(i, new ItemStack(fuels[i]));
        bag.setItem(53, new ItemStack(ModItems.EMBER));
        int pouch = 48;
        check(h, menu.quickMoveStack(p, pouch + 53).isEmpty() && menu.clickMenuButton(p, 2), "Pouch slots reject clicks until the chosen page is visible");
        menu.quickMoveStack(p, pouch + 53);
        check(h, menu.clickMenuButton(p, 1), "The first pouch page opens inside the same furnace");
        for (int i = 0; i < fuels.length; i++) menu.quickMoveStack(p, pouch + i);
        check(h, Arrays.stream(PrimitiveFurnaces.FUEL_SLOTS).allMatch(i -> !furnace.getItem(i).isEmpty()) && Embers.is(furnace.getItem(1)), "Manual moves fill the ten cells with one ember and nine fuel kinds");
        PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, furnace.getItem(3).isEmpty() && PrimitiveFurnaces.burning(furnace), "First mixed fuel ignites");
        for(int i = 0; i < 50; i++) PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, furnace.getItem(4).isEmpty() && PrimitiveFurnaces.burning(furnace) && !furnace.getItem(1).has(ModComponents.EMBER_DEADLINE), "Next fuel automatically takes over and keeps ember maintained");
        check(h, count(p, Items.OAK_LOG) == 1, "Fuel beyond ten available slots stays safely in pouch");
        check(h, PrimitiveFurnaces.select(p, menu, "primitive_survival:bow_drill").equals("missing_station"), "Hand recipes cannot be used in furnace");
        h.succeed();
    }
    @GameTest(maxTicks = 450) public void storedEmberExpiresInLoadedChest(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(1,2,1)); h.getLevel().setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        var chest = (ChestBlockEntity)h.getLevel().getBlockEntity(pos); var ember = new ItemStack(ModItems.EMBER);
        Embers.resume(ember, h.getLevel()); chest.setItem(0, ember);
        var lootPos = pos.offset(3,0,0); h.getLevel().setBlock(lootPos, Blocks.CHEST.defaultBlockState(), 3);
        var unopened = (ChestBlockEntity)h.getLevel().getBlockEntity(lootPos);
        unopened.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, net.minecraft.resources.Identifier.parse("minecraft:chests/simple_dungeon")));
        h.runAfterDelay(401, () -> {
            check(h, chest.getItem(0).isEmpty(), "Stored ember also expires after 20 seconds");
            check(h, unopened.getLootTable() != null, "Ember scanning never opens or generates untouched chest loot");
            h.succeed();
        });
    }
    @GameTest public void furnaceIgnitionTenFuelsExplicitRecipeCopyAndExtinction(GameTestHelper h) {
        var p = player(h); var pos = h.absolutePos(new BlockPos(1,2,1)); p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
        var furnace = (FurnaceBlockEntity)h.getLevel().getBlockEntity(pos);
        var access = (FurnaceAccess)furnace; var menu = new PrimitiveFurnaceMenu(1, p.getInventory(), furnace); p.containerMenu = menu;
        check(h, furnace.getContainerSize() == 12 && menu.slots.size() == 48 + MaterialPouch.SIZE
            && menu.slots.stream().filter(net.minecraft.world.inventory.Slot::isActive).count() == 48,
            "Two process slots and ten fuel slots above one visible inventory");
        furnace.setItem(0, new ItemStack(Items.CLAY_BALL)); furnace.setItem(1, new ItemStack(Items.COAL));
        PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, !PrimitiveFurnaces.burning(furnace), "Fuel alone cannot ignite");
        furnace.setItem(3, new ItemStack(ModItems.EMBER));
        PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, PrimitiveFurnaces.burning(furnace) && !furnace.getItem(3).has(ModComponents.EMBER_DEADLINE), "Ember and fuel ignite; source ember maintained");
        for(int i = 0; i < 210; i++) PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, furnace.getItem(2).is(Items.BRICK), "Manual input selects a native smelting recipe without the book");
        furnace.setItem(2, ItemStack.EMPTY); access.primitive$recipe("");
        MaterialPouch.get(p).setItem(0, new ItemStack(Items.CLAY_BALL, 2));
        String brick = "primitive_survival:furnace/minecraft/brick";
        check(h, PrimitiveFurnaces.select(p, menu, brick).isEmpty(), "Furnace book selects brick");
        check(h, PrimitiveFurnaces.select(p, menu, brick).isEmpty() && furnace.getItem(0).getCount() == 2, "Furnace repeat click queues two");
        for(int i = 0; i < 400; i++) PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, furnace.getItem(2).is(Items.BRICK) && furnace.getItem(2).getCount() == 2, "Normal cooking time and explicit selected output");
        check(h, furnace.getRecipesToAwardAndPopExperience(h.getLevel(), p.position()).stream().anyMatch(r -> r.id().identifier().toString().equals("minecraft:brick")), "Native recipe experience accounting preserved");
        menu.clicked(3, 0, ContainerInput.PICKUP, p);
        check(h, Embers.is(menu.getCarried()) && menu.getCarried().has(ModComponents.EMBER_DEADLINE) && Embers.is(furnace.getItem(3)), "Burning ember extraction copies and starts decay");
        menu.setCarried(ItemStack.EMPTY); access.primitive$data().set(0, 1);
        PrimitiveFurnaces.tick(h.getLevel(), pos, furnace.getBlockState(), furnace);
        check(h, !PrimitiveFurnaces.burning(furnace) && furnace.getItem(3).has(ModComponents.EMBER_DEADLINE), "Extinguished source resumes 20-second decay");
        menu.clicked(3, 0, ContainerInput.PICKUP, p);
        check(h, Embers.is(menu.getCarried()) && furnace.getItem(3).isEmpty(), "Dying ember moves, never copies");
        h.succeed();
    }
}
