package dev.primitivesurvival.test;

import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.painting.PaintColour;
import dev.primitivesurvival.painting.Paints;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class ShovelsAndHorns2880GameTests {
    private static final String P = "primitive_survival:";

    private static void check(GameTestHelper h, boolean condition, String reason) {
        h.assertTrue(condition, Component.literal(reason));
    }

    @GameTest
    public void tacklePersistsAndSelectsFishLoot(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var grid = player.inventoryMenu.getCraftSlots();
        player.getInventory().setItem(0, new ItemStack(ModItems.STONE_KNIFE));
        grid.setItem(1, new ItemStack(RecipeCatalog.item(P+"refined_beeswax_piece")));
        grid.setItem(4, new ItemStack(ModItems.BRANCH));
        grid.setItem(7, Paints.stack(PaintColour.base(0xe44627)));
        HandCrafting.refresh(player);
        check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty(), "The float requires both a knife and an axe");
        player.getInventory().setItem(1, new ItemStack(ModItems.STONE_AXE));
        grid.setItem(7, Paints.stack(PaintColour.base(0x244ab3)));
        HandCrafting.refresh(player);
        check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty(), "The red paint ingredient previews and validates its actual color");
        grid.setItem(7, Paints.stack(PaintColour.base(0xe44627)));
        HandCrafting.refresh(player);
        check(h, HandCrafting.craft(player, P+"fishing_float", 1, Map.of()).equals("crafted:1")
            && player.getInventory().countItem(ModItems.FISHING_FLOAT) == 1
            && player.getInventory().getItem(0).getDamageValue() == 1 && player.getInventory().getItem(1).getDamageValue() == 1
            && grid.isEmpty(), "The vertical wax, branch and red paint recipe spends both tool uses");

        String group = P+"attach_fishing_tackle";
        String floatRecipe = P+"attach_fishing_float";
        String sinker = P+"attach_fishing_sinker";
        check(h, RecipeCatalog.bookGroup(floatRecipe).equals(group) && RecipeCatalog.bookGroup(sinker).equals(group)
            && RecipeCatalog.bookVariants(group).equals(List.of(group,floatRecipe,sinker))
            && RecipeCatalog.bookEntries().noneMatch(entry -> Set.of(floatRecipe,sinker).contains(entry.getKey())),
            "The book exposes one entry for all three attachment recipes");
        var row = RecipeCatalog.bookRow(group, sinker);
        check(h, row.get("recipe_label").getAsString().equals("primitive.recipe.attach_fishing_tackle")
            && RecipeBookPresentation.ingredientChoices(RecipeBookPresentation.displayVariant(row, 0), 3).equals(List.of(P+"fishing_float"))
            && RecipeBookPresentation.ingredientChoices(RecipeBookPresentation.displayVariant(row, 0), 5).equals(List.of(P+"lead_nugget"))
            && RecipeBookPresentation.ingredientChoices(RecipeBookPresentation.displayVariant(row, 20), 3).equals(List.of(P+"fishing_float"))
            && RecipeBookPresentation.ingredientChoices(RecipeBookPresentation.displayVariant(row, 20), 5).isEmpty()
            && RecipeBookPresentation.ingredientChoices(RecipeBookPresentation.displayVariant(row, 40), 3).equals(List.of(P+"lead_nugget")),
            "The same entry previews both parts together and each part individually");

        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(Items.FISHING_ROD));
        player.getInventory().setItem(1, new ItemStack(Minerals.LEAD_NUGGET));
        player.getInventory().setItem(2, new ItemStack(ModItems.FISHING_FLOAT));
        int both = FishingTackle.FLOAT | FishingTackle.SINKER;
        check(h, HandCrafting.select(player, group).isEmpty() && HandCrafting.selected(player).equals(group)
            && FishingTackle.on(player.inventoryMenu.getResultSlot().getItem())==both,
            "The book prepares both parts when they are available");
        grid.clearContent();

        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(Items.FISHING_ROD));
        player.getInventory().setItem(1, new ItemStack(Minerals.LEAD_NUGGET));
        check(h, HandCrafting.select(player, group).isEmpty() && HandCrafting.selected(player).equals(sinker)
            && FishingTackle.on(player.inventoryMenu.getResultSlot().getItem())==FishingTackle.SINKER,
            "Selecting the group prepares the available sinker without a float");
        grid.clearContent();
        player.getInventory().clearContent();

        var rod = new ItemStack(Items.FISHING_ROD);
        rod.set(DataComponents.MAX_DAMAGE, 96);
        rod.setDamageValue(17);
        rod.set(DataComponents.CUSTOM_NAME, Component.literal("The old rod"));
        grid.setItem(3, new ItemStack(ModItems.FISHING_FLOAT, 2));
        grid.setItem(7, new ItemStack(Minerals.LEAD_NUGGET, 2));
        grid.setItem(0, rod.copy());
        HandCrafting.refresh(player);
        check(h, HandCrafting.selected(player).equals(group) && FishingTackle.on(player.inventoryMenu.getResultSlot().getItem())==both
            && HandCrafting.craft(player, group, 1, Map.of(), false).equals("crafted:1"),
            "Manual placement attaches both parts in one craft");
        var combined = player.inventoryMenu.getCarried();
        check(h, FishingTackle.on(combined)==both && combined.getDamageValue()==17 && combined.getMaxDamage()==96
            && combined.getHoverName().equals(rod.getHoverName()) && grid.getItem(0).isEmpty()
            && grid.getItem(3).getCount()==1 && grid.getItem(7).getCount()==1,
            "The combined craft keeps the rod's name and wear and spends one of each part");
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        for (int flags : new int[]{FishingTackle.FLOAT, FishingTackle.SINKER, both}) {
            var fitted = rod.copy();
            fitted.set(ModComponents.FISHING_TACKLE, flags);
            grid.setItem(0, fitted);
            HandCrafting.refresh(player);
            check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty()
                && grid.getItem(3).getCount()==1 && grid.getItem(7).getCount()==1,
                "The combined recipe does not accept a rod with a duplicate part");
        }
        grid.clearContent();
        for (boolean floatFirst : new boolean[]{true, false}) {
            ItemStack fitted = rod.copy();
            for (boolean addFloat : new boolean[]{floatFirst, !floatFirst}) {
                int flag = addFloat ? FishingTackle.FLOAT : FishingTackle.SINKER;
                Item part = addFloat ? ModItems.FISHING_FLOAT : Minerals.LEAD_NUGGET;
                String recipe = P+(addFloat ? "attach_fishing_float" : "attach_fishing_sinker");
                grid.setItem(8, fitted);
                grid.setItem(1, new ItemStack(part, 2));
                int expected = FishingTackle.on(fitted) | flag;
                HandCrafting.refresh(player);
                check(h, FishingTackle.on(player.inventoryMenu.getResultSlot().getItem()) == expected,
                    "The native preview shows the added part and retains the previous part");
                check(h, HandCrafting.craft(player, recipe, 1, Map.of(), false).equals("crafted:1"), "The native crafting output can be taken");
                fitted = player.inventoryMenu.getCarried().copy();
                player.inventoryMenu.setCarried(ItemStack.EMPTY);
                check(h, FishingTackle.on(fitted) == expected && fitted.getDamageValue() == 17 && fitted.getMaxDamage() == 96
                    && fitted.getHoverName().getString().equals("The old rod") && grid.getItem(1).getCount() == 1 && grid.getItem(8).isEmpty(),
                    "Installing one part preserves the worn rod and consumes precisely one part");
                grid.setItem(8, fitted);
                HandCrafting.refresh(player);
                check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty(), "A duplicate attachment consumes nothing");
                grid.clearContent();
            }
            check(h, FishingTackle.on(fitted) == (FishingTackle.FLOAT | FishingTackle.SINKER), "Both attachment orders are supported");
        }

        var level = h.getLevel();
        player.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 12, 2))));
        for (int flags = 0; flags < 4; flags++) {
            var castRod = rod.copy();
            if (flags != 0) castRod.set(ModComponents.FISHING_TACKLE, flags);
            player.setItemInHand(InteractionHand.OFF_HAND, castRod);
            Items.FISHING_ROD.use(level, player, InteractionHand.OFF_HAND);
            var hook = player.fishing;
            check(h, hook != null && ((FishingTackle.Cast)hook).primitive$tackle() == flags, "Cast snapshots tackle from the hand actually used");
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, hook.position())
                .withParameter(LootContextParams.TOOL, castRod).withParameter(LootContextParams.THIS_ENTITY, hook)
                .withLuck(3).create(LootContextParamSets.FISHING);
            var loot = level.getServer().reloadableRegistries().getLootTable(FishingTackle.loot(flags));
            var caught = new java.util.HashSet<Item>();
            for (long seed = 1; seed <= 128; seed++) {
                var result = loot.getRandomItems(params, seed * 12377);
                check(h, result.size() == 1 && result.getFirst().getCount() == 1, "Each bite awards exactly one fish");
                caught.add(result.getFirst().getItem());
            }
            check(h, caught.equals(FishingTackle.has(flags, FishingTackle.SINKER)
                ? Set.of(Items.COD, Items.PUFFERFISH, Items.SALMON, Items.TROPICAL_FISH)
                : Set.of(Items.SALMON, Items.TROPICAL_FISH)), "The sinker adds cod and pufferfish to the shallow fish");
            hook.discard();
        }
        h.succeed();
    }

    @GameTest
    public void oceanFishingMatchesEveryWeightAtTheBobberBiome(GameTestHelper h) {
        record CatchWeights(ResourceKey<Biome> biome, int[] shallow, int[] weighted) {}
        // Arrays list cod, salmon, pufferfish, and tropical fish in that order.
        var rows = List.of(
            new CatchWeights(Biomes.WARM_OCEAN, new int[]{0, 0, 0, 100}, new int[]{0, 0, 35, 65}),
            new CatchWeights(Biomes.LUKEWARM_OCEAN, new int[]{35, 0, 0, 65}, new int[]{45, 0, 20, 35}),
            new CatchWeights(Biomes.DEEP_LUKEWARM_OCEAN, new int[]{55, 0, 0, 45}, new int[]{60, 0, 25, 15}),
            new CatchWeights(Biomes.OCEAN, new int[]{70, 30, 0, 0}, new int[]{85, 15, 0, 0}),
            new CatchWeights(Biomes.DEEP_OCEAN, new int[]{80, 20, 0, 0}, new int[]{92, 8, 0, 0}),
            new CatchWeights(Biomes.COLD_OCEAN, new int[]{30, 70, 0, 0}, new int[]{50, 50, 0, 0}),
            new CatchWeights(Biomes.DEEP_COLD_OCEAN, new int[]{45, 55, 0, 0}, new int[]{65, 35, 0, 0}),
            new CatchWeights(Biomes.FROZEN_OCEAN, new int[]{5, 95, 0, 0}, new int[]{15, 85, 0, 0}),
            new CatchWeights(Biomes.DEEP_FROZEN_OCEAN, new int[]{15, 85, 0, 0}, new int[]{30, 70, 0, 0}),
            new CatchWeights(Biomes.RIVER, new int[]{0, 25, 0, 2}, new int[]{60, 25, 13, 2})
        );
        var level = h.getLevel();
        var chunk = level.getChunkAt(h.absolutePos(new BlockPos(3, 0, 3)));
        int sectionY = 160;
        var origin = new BlockPos(chunk.getPos().getMinBlockX() + 8, sectionY + 8, chunk.getPos().getMinBlockZ() + 8);
        int quartX = QuartPos.fromBlock(chunk.getPos().getMinBlockX());
        int quartY = QuartPos.fromBlock(sectionY);
        int quartZ = QuartPos.fromBlock(chunk.getPos().getMinBlockZ());
        var section = chunk.getSection(chunk.getSectionIndex(sectionY));
        var before = section.copy();
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        var player = Molar2812GameTests.player(h);
        player.setPos(Vec3.atCenterOf(origin.above(20)));
        try {
            for (var row : rows) {
                var biome = biomes.getOrThrow(row.biome());
                section.fillBiomesFromNoise((x, y, z) -> biome, quartX, quartY, quartZ);
                check(h, level.getBiome(origin).is(row.biome()), "The bobber samples the intended biome");
                check(h, !level.getBiome(player.blockPosition()).is(row.biome()), "The angler stands in a separate biome");
                for (int flags = 0; flags < 4; flags++) {
                    var rod = new ItemStack(Items.FISHING_ROD);
                    if (flags != 0) rod.set(ModComponents.FISHING_TACKLE, flags);
                    player.setItemInHand(InteractionHand.OFF_HAND, rod);
                    Items.FISHING_ROD.use(level, player, InteractionHand.OFF_HAND);
                    var hook = player.fishing;
                    check(h, hook != null && ((FishingTackle.Cast)hook).primitive$tackle() == flags, "Casting stores this rod's tackle");
                    hook.setPos(Vec3.atCenterOf(origin));
                    var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, hook.position())
                        .withParameter(LootContextParams.TOOL, rod).withParameter(LootContextParams.THIS_ENTITY, hook)
                        .withLuck(3).create(LootContextParamSets.FISHING);
                    var table = level.getServer().reloadableRegistries().getLootTable(FishingTackle.loot(flags));
                    var expected = FishingTackle.has(flags, FishingTackle.SINKER) ? row.weighted() : row.shallow();
                    checkCatchWeights(h, table, params, expected, row.biome().identifier() + " tackle " + flags);
                    hook.discard();
                }
            }
        } finally {
            section.fillBiomesFromNoise((x, y, z) -> before.getNoiseBiome(x - quartX, y - quartY, z - quartZ),
                quartX, quartY, quartZ);
        }
        h.succeed();
    }

    private static void checkCatchWeights(GameTestHelper h, LootTable table, LootParams params, int[] expected, String label) {
        var species = List.of(Items.COD, Items.SALMON, Items.PUFFERFISH, Items.TROPICAL_FISH);
        int total = Arrays.stream(expected).sum();
        int[] observed = new int[species.size()];
        for (int roll = 0; roll < total; roll++) {
            int index = roll;
            var result = table.getRandomItems(params, new LegacyRandomSource(0) {
                @Override public int nextInt(int bound) {
                    check(h, bound == total, label + " total weight " + bound);
                    return index;
                }
            });
            check(h, result.size() == 1 && result.getFirst().getCount() == 1, label + " yields one fish");
            int caught = species.indexOf(result.getFirst().getItem());
            check(h, caught >= 0, label + " yields an existing fish species");
            observed[caught]++;
        }
        check(h, Arrays.equals(expected, observed), label + " expected " + Arrays.toString(expected) + ", caught " + Arrays.toString(observed));
    }

    @GameTest
    public void pufferfishCoatsEightArrowsAndTheProjectileAppliesPoisonTwo(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var grid = player.inventoryMenu.getCraftSlots();
        grid.setItem(2, new ItemStack(Items.PUFFERFISH));
        grid.setItem(7, new ItemStack(ModItems.FIRED_BOWL));
        HandCrafting.refresh(player);
        check(h, HandCrafting.craft(player, P+"archery/poison_bowl", 1, Map.of(), false).equals("crafted:1"), "Raw pufferfish fills a fired bowl");
        var fresh = player.inventoryMenu.getCarried().copy();
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        check(h, fresh.is(ModItems.POISON_BOWL) && fresh.getMaxDamage()==8 && fresh.getDamageValue()==0 && grid.isEmpty(), "A full poison bowl has eight doses");

        String recipe = P+"archery/poison_arrow";
        var row = RecipeCatalog.bookRow(recipe, recipe);
        check(h, !RecipeCatalog.all().containsKey(P+"archery/poison_arrows_batch")
            && RecipeBookPresentation.ingredientChoices(row, 3).equals(List.of(P+"stone_arrow")),
            "The recipe book shows one ordinary mod arrow and has no eight-arrow recipe");
        grid.setItem(1, fresh);
        for (int dose = 1; dose <= 8; dose++) {
            if (dose == 1) grid.setItem(8, new ItemStack(Archery.ARROW, 8));
            if (dose == 8) grid.setItem(8, new ItemStack(Items.ARROW));
            HandCrafting.refresh(player);
            check(h, player.inventoryMenu.getResultSlot().getItem().getCount()==1
                && HandCrafting.craft(player, recipe, 1, Map.of(), false).equals("crafted:1")
                && player.inventoryMenu.getCarried().is(Archery.POISON_ARROW)
                && grid.getItem(8).getCount()==8-dose, "Coating consumes one arrow per dose and still accepts an existing vanilla arrow");
            var container = grid.getItem(1);
            check(h, dose < 8 ? container.is(ModItems.POISON_BOWL) && container.getDamageValue()==dose : container.is(ModItems.FIRED_BOWL),
                "The same vessel spends one dose at a time and empties on the eighth");
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        }

        var level = h.getLevel();
        var bow = new ItemStack(Archery.LONGBOW);
        var ammo = new ItemStack(Archery.POISON_ARROW);
        var arrowName = Component.literal("Named arrow");
        ammo.set(DataComponents.CUSTOM_NAME, arrowName);
        player.getInventory().setItem(0, ammo);
        check(h, player.getProjectile(bow).is(Archery.POISON_ARROW), "The normal longbow selects a poison arrow from the inventory");
        var arrow = ((ArrowItem) Archery.POISON_ARROW).createArrow(level, ammo, player, bow);
        var animal = h.spawn(EntityTypes.COW, new BlockPos(2, 140, 2));
        animal.setNoAi(true);
        var target = animal.getBoundingBox().getCenter();
        arrow.setPos(target.add(0, 0, -2));
        arrow.shoot(0, 0, 1, 1.25F, 0);
        level.addFreshEntity(arrow);
        for (int tick = 0; tick < 4 && !animal.hasEffect(MobEffects.POISON); tick++) arrow.tick();
        var poison = animal.getEffect(MobEffects.POISON);
        check(h, poison != null && poison.getDuration()==100 && poison.getAmplifier()==1, "A real projectile hit applies Poison II for exactly 100 ticks");
        var restored = (Archery.StoneArrow) Mercenary288Cases.reload(arrow);
        check(h, restored.getItem().is(Archery.POISON_ARROW), "The fired poison arrow keeps its visual type through reload");
        arrow.discard();
        player.getInventory().setItem(0, ItemStack.EMPTY);
        restored.shakeTime = 0;
        restored.playerTouch(player);
        check(h, restored.isRemoved() && player.getInventory().countItem(Archery.ARROW)==1
            && player.getInventory().countItem(Archery.POISON_ARROW)==0
            && player.getInventory().contains(stack -> stack.is(Archery.ARROW) && arrowName.equals(stack.get(DataComponents.CUSTOM_NAME))),
            "Pickup after reload returns one ordinary stone arrow and preserves its custom name");
        h.succeed();
    }

    @GameTest
    public void hooksCraftAndSetNativeRodDurability(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var grid = player.inventoryMenu.getCraftSlots();
        grid.setItem(2, new ItemStack(Items.BONE));
        HandCrafting.refresh(player);
        check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty() && grid.getItem(2).is(Items.BONE),
            "Carving one bone requires a knife");
        player.getInventory().setItem(0, new ItemStack(ModItems.STONE_KNIFE));
        HandCrafting.refresh(player);
        check(h, HandCrafting.craft(player, P+"bone_fishing_hook", 1, Map.of()).equals("crafted:1")
            && grid.isEmpty() && player.getInventory().countItem(ModItems.BONE_FISHING_HOOK)==1
            && player.getInventory().getItem(0).getDamageValue()==1, "Carving consumes one bone and one knife wear");

        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(3,140,3));
        level.setBlock(pos, Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(), 3);
        var hearth = (FacilityBlockEntity)level.getBlockEntity(pos);
        player.setPos(Vec3.atCenterOf(pos));
        hearth.bind(player);
        player.containerMenu=new dev.primitivesurvival.metallurgy.FacilityMenu(1,player.getInventory(),hearth);
        var ores = List.of(Minerals.BRONZE_NUGGET, Items.IRON_NUGGET);
        var hooks = List.of(ModItems.BONE_FISHING_HOOK, ModItems.BRONZE_FISHING_HOOK, ModItems.IRON_FISHING_HOOK);
        for (int metal=0; metal<ores.size(); metal++) {
            hearth.clearContent();
            hearth.selected = "";
            hearth.progress = 0;
            hearth.burn = 500;
            player.getInventory().setItem(0, new ItemStack(ModItems.IRON_HAMMER));
            hearth.setItem(4, new ItemStack(ores.get(metal)));
            for (int tick=0; tick<159; tick++) FacilityBlockEntity.tick(level, pos, hearth.getBlockState(), hearth);
            check(h, hearth.getItem(FacilityBlockEntity.OUTPUT).isEmpty(), "Metal hooks take 160 ticks in the large hearth");
            FacilityBlockEntity.tick(level, pos, hearth.getBlockState(), hearth);
            check(h, hearth.getItem(FacilityBlockEntity.OUTPUT).is(hooks.get(metal+1)) && hearth.getItem(4).isEmpty()
                && player.getInventory().getItem(0).getDamageValue()==1, "Both metal hooks use one nugget and one hammer wear");
        }

        player.containerMenu=player.inventoryMenu;
        for (Item hook : hooks) {
            player.getInventory().clearContent();
            grid.setItem(6, new ItemStack(ModItems.THICK_BRANCH));
            grid.setItem(4, new ItemStack(ModItems.ROPE));
            grid.setItem(8, new ItemStack(hook));
            int maximum = hook.getDefaultInstance().getMaxDamage();
            HandCrafting.refresh(player);
            var preview = player.inventoryMenu.getResultSlot().getItem();
            check(h, preview.is(Items.FISHING_ROD) && preview.getMaxDamage()==maximum, "Rod previews the chosen hook durability");
            check(h, HandCrafting.craft(player, P+"fishing_rod", 1, Map.of()).equals("crafted:1") && grid.isEmpty(),
                "The reference layout crafts one native rod and consumes all three materials");
            var rod = player.getInventory().getItem(0);
            check(h, rod.is(Items.FISHING_ROD) && rod.getMaxDamage()==maximum, "Delivered rod retains the chosen durability");
            player.setItemInHand(InteractionHand.MAIN_HAND, rod);
            Items.FISHING_ROD.use(level, player, InteractionHand.MAIN_HAND);
            check(h, player.fishing!=null, "The crafted rod casts a native bobber");
            player.fishing.setOnGround(true);
            Items.FISHING_ROD.use(level, player, InteractionHand.MAIN_HAND);
            check(h, player.fishing==null && rod.getDamageValue()==2 && rod.getMaxDamage()==maximum,
                "Native retrieval applies wear without resetting the hook's maximum durability");
        }

        grid.setItem(6, new ItemStack(ModItems.BRANCH));
        grid.setItem(4, new ItemStack(ModItems.ROPE));
        grid.setItem(8, new ItemStack(ModItems.BONE_FISHING_HOOK));
        HandCrafting.refresh(player);
        check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty(), "The rod requires a large branch");
        grid.setItem(6, new ItemStack(ModItems.THICK_BRANCH));
        grid.setItem(8, new ItemStack(ModItems.CHERT_FLAKE));
        HandCrafting.refresh(player);
        check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty(), "The rod requires a carved or forged hook");
        h.succeed();
    }

    @GameTest
    public void stoneShovelUsesTheFourRocksAndTheVerticalHandPattern(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var grid = player.inventoryMenu.getCraftSlots();
        var rocks = List.of(ModItems.HORNFELS_PEBBLE, ModItems.QUARTZITE_PEBBLE, ModItems.GRANITE_PEBBLE, ModItems.BASALT_PEBBLE);
        for (Item rock : rocks) for (Item handle : List.of(ModItems.BRANCH, Items.BAMBOO)) {
            grid.setItem(1, new ItemStack(rock));
            grid.setItem(4, new ItemStack(handle));
            grid.setItem(7, new ItemStack(ModItems.ROPE));
            HandCrafting.refresh(player);
            check(h, player.inventoryMenu.getResultSlot().getItem().is(Items.STONE_SHOVEL), "Each specified pebble previews the same stone shovel");
            check(h, HandCrafting.craft(player, P+"stone_shovel", 1, Map.of()).equals("crafted:1") && grid.isEmpty(),
                "Hands consume a pebble, either handle and rope without an extra tool");
        }
        var row = RecipeCatalog.all().get(P+"stone_shovel");
        var recipe = RecipeCatalog.resolve(P+"stone_shovel",row,true);
        grid.setItem(1, new ItemStack(ModItems.STONE_PEBBLE));
        grid.setItem(4, new ItemStack(ModItems.BRANCH));
        grid.setItem(7, new ItemStack(ModItems.ROPE));
        check(h, RecipeLayout.forGrid(row,recipe,grid)==null, "Ordinary stone pebble is outside the four choices");
        grid.setItem(1, new ItemStack(ModItems.ROPE));
        grid.setItem(7, new ItemStack(ModItems.HORNFELS_PEBBLE));
        check(h, RecipeLayout.forGrid(row,recipe,grid)==null, "Inverting the rock and binding fails");
        h.succeed();
    }

    @GameTest
    public void bambooSubstitutesForMediumBranchesAndAppearsInTheBook(GameTestHelper h) {
        Set<String> handles = Set.of(P+"branch", "minecraft:bamboo");
        var catalog = RecipeCatalog.all();
        int count = 0;
        for (var entry : catalog.entrySet()) {
            var row = entry.getValue();
            var recipe = RecipeCatalog.resolve(entry.getKey(), row, true);
            var cells = RecipeLayout.cells(row, 0, recipe.materials());
            for (var cell : cells) {
                if (!recipe.materials().get(cell.ingredient()).items().equals(handles)) continue;
                check(h, Set.copyOf(RecipeBookPresentation.ingredientChoices(row, cell.slot())).equals(handles)
                    && !RecipeBookPresentation.ingredientItem(row, cell.slot(), 0)
                        .equals(RecipeBookPresentation.ingredientItem(row, cell.slot(), 20)),
                    "Both material icons cycle in the recipe slot: "+entry.getKey());
                count++;
            }
        }
        check(h, count == 26, "24 hand or facility layouts and the two native charcoal book entries expose both inputs");

        var recipeKey = ResourceKey.create(Registries.RECIPE, Identifier.parse(P+"medium_branch_charcoal"));
        var smelting = (AbstractCookingRecipe)h.getLevel().getServer().getRecipeManager().byKey(recipeKey).orElseThrow().value();
        for (Item material : List.of(ModItems.BRANCH, Items.BAMBOO))
            check(h, smelting.input().test(new ItemStack(material)), "Native charcoal recipe accepts both materials");

        for (String id : List.of("torch", "unlit_torch", "atlatl")) {
            var row = catalog.get(P+id);
            var recipe = RecipeCatalog.resolve(P+id, row, true);
            String shaft = P+(id.equals("atlatl")?"thick_branch":"branch");
            var cell = RecipeLayout.cells(row, 0, recipe.materials()).stream()
                .filter(slot -> recipe.materials().get(slot.ingredient()).items().contains(shaft)).findFirst().orElseThrow();
            check(h, RecipeBookPresentation.ingredientChoices(row, cell.slot()).equals(List.of(shaft)),
                "Torch and atlatl retain their original branch requirement: "+id);
        }
        h.succeed();
    }

    @GameTest
    public void bothShovelHeadsForgeInSixVerticalPairsAndAssembleByHand(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2,140,2));
        world.setBlock(pos, Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(), 3);
        var hearth = (FacilityBlockEntity)world.getBlockEntity(pos);
        player.setPos(Vec3.atCenterOf(pos));
        hearth.bind(player);
        player.containerMenu=new dev.primitivesurvival.metallurgy.FacilityMenu(1,player.getInventory(),hearth);
        for (String metal : List.of("iron","bronze")) {
            String headId = P+metal+"_shovel_head";
            var head = RecipeCatalog.item(headId);
            var ingot = metal.equals("iron") ? Items.IRON_INGOT : Minerals.BRONZE_INGOT;
            var shovel = metal.equals("iron") ? Items.IRON_SHOVEL : RecipeCatalog.item(P+"bronze_shovel");
            var row = RecipeCatalog.all().get(headId);
            var recipe = RecipeCatalog.resolve(headId,row,true);
            var grid = new SimpleContainer(9);
            for (int first = 0; first < 9; first++) {
                grid.clearContent();
                grid.setItem(first,new ItemStack(ingot,2));
                check(h, RecipeLayout.forGrid(row,recipe,grid)==null, "Two ingots stacked in one cell cannot forge a head");
                for (int second = first+1; second < 9; second++) {
                    grid.clearContent();
                    grid.setItem(first,new ItemStack(ingot));
                    grid.setItem(second,new ItemStack(ingot));
                    check(h, (RecipeLayout.forGrid(row,recipe,grid)!=null)==(second-first==3),
                        "Only the six adjacent vertical cell pairs qualify");
                }
            }
            check(h, !new FacilityBlockEntity(pos, Facilities.BLOCKS[Facilities.SMALL].defaultBlockState()).supports(row),
                "The small hearth cannot forge shovel heads");

            player.containerMenu=new dev.primitivesurvival.metallurgy.FacilityMenu(1,player.getInventory(),hearth);
            for (int top = 0; top < 6; top++) {
                hearth.clearContent();
                hearth.selected = "";
                hearth.progress = 0;
                hearth.burn = 500;
                player.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
                hearth.setItem(top,new ItemStack(ingot));
                FacilityBlockEntity.tick(world,pos,hearth.getBlockState(),hearth);
                check(h, hearth.selected.equals(P+metal+"_plates"), "A single ingot still defaults to plates");
                hearth.setItem(top+3,new ItemStack(ingot));
                for (int tick = 0; tick < 199; tick++) FacilityBlockEntity.tick(world,pos,hearth.getBlockState(),hearth);
                check(h, hearth.selected.equals(headId) && hearth.getItem(FacilityBlockEntity.OUTPUT).isEmpty()
                    && hearth.getItem(top).is(ingot) && hearth.getItem(top+3).is(ingot), "Split ingots switch to the timed shovel-head layout");
                FacilityBlockEntity.tick(world,pos,hearth.getBlockState(),hearth);
                check(h, hearth.getItem(FacilityBlockEntity.OUTPUT).is(head) && hearth.getItem(top).isEmpty()
                    && hearth.getItem(top+3).isEmpty() && player.getInventory().getItem(0).getDamageValue()==2,
                    "Forging consumes one ingot from each cell and two hammer durability");
            }

            player.containerMenu=player.inventoryMenu;
            player.inventoryMenu.getCraftSlots().setItem(2,new ItemStack(head));
            player.inventoryMenu.getCraftSlots().setItem(6,new ItemStack(ModItems.BRANCH));
            HandCrafting.refresh(player);
            String assembly = P+(metal.equals("iron")?"forged_iron_shovel":"bronze_shovel");
            check(h, HandCrafting.craft(player,assembly,1,Map.of()).equals("crafted:1")
                && player.getInventory().countItem(shovel)==1 && player.inventoryMenu.getCraftSlots().isEmpty(),
                "Metal head and medium branch assemble in scattered hand cells");
        }
        h.succeed();
    }

    @GameTest
    public void shovelsMineBelowVanillaAndMetalMiningProgressMatches(GameTestHelper h) {
        var stone = new ItemStack(Items.STONE_SHOVEL);
        var iron = new ItemStack(Items.IRON_SHOVEL);
        var bronze = new ItemStack(RecipeCatalog.item(P+"bronze_shovel"));
        var p = Molar2812GameTests.player(h);
        var pos = p.blockPosition();
        p.setOnGround(true);
        for (var block : List.of(Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL)) {
            var state = block.defaultBlockState();
            check(h, stone.getDestroySpeed(state)==3F && stone.getDestroySpeed(state)<ToolMaterial.STONE.speed()
                && iron.getDestroySpeed(state)==5F && iron.getDestroySpeed(state)<ToolMaterial.IRON.speed(), "Shovel speed bonus is reduced on diggable blocks");
            p.setItemInHand(InteractionHand.MAIN_HAND,iron);
            float progress = state.getDestroyProgress(p,h.getLevel(),pos);
            p.setItemInHand(InteractionHand.MAIN_HAND,bronze);
            check(h, bronze.isCorrectToolForDrops(state) && bronze.getDestroySpeed(state)==iron.getDestroySpeed(state)
                && state.getDestroyProgress(p,h.getLevel(),pos)==progress, "Bronze and iron give identical survival digging progress");
        }
        check(h, bronze.getMaxDamage()==400 && iron.getMaxDamage()==500
            && Objects.equals(bronze.get(DataComponents.ATTRIBUTE_MODIFIERS),iron.get(DataComponents.ATTRIBUTE_MODIFIERS))
            && Objects.equals(bronze.get(DataComponents.ATTACK_RANGE),iron.get(DataComponents.ATTACK_RANGE)),
            "Metal shovels match in digging and combat while their durability differs");
        h.succeed();
    }

    @GameTest
    public void goatsYieldNoHornsAndLegacyItemsBecomeSilentMaterials(GameTestHelper h) {
        var p = Molar2812GameTests.player(h);
        var world = h.getLevel();
        var goat = EntityTypes.GOAT.create(world,EntitySpawnReason.COMMAND);
        goat.setPos(p.getX()+1,p.getY(),p.getZ());
        goat.setNoAi(true);
        world.addFreshEntity(goat);

        var legacy = goat.createHorn();
        legacy.set(DataComponents.CUSTOM_NAME,Component.literal("Old horn"));
        var material = dev.primitivesurvival.world.VanillaReplacements.convert(legacy);
        check(h, legacy.is(Items.GOAT_HORN) && legacy.has(DataComponents.INSTRUMENT)
            && material.is(ModItems.MOUFLON_HORN) && !material.has(DataComponents.INSTRUMENT)
            && material.getHoverName().getString().equals("Old horn"), "Legacy instruments migrate with their custom name");
        p.setItemInHand(InteractionHand.MAIN_HAND,material);
        check(h, material.use(world,p,InteractionHand.MAIN_HAND)==net.minecraft.world.InteractionResult.PASS
            && !p.isUsingItem(), "The horn is a passive crafting material");

        check(h,goat.dropHorn() && (!goat.hasLeftHorn() || !goat.hasRightHorn()),
            "A ram still changes the goat's visible horns");
        var bodies = world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, goat.getBoundingBox().inflate(3),
            drop->drop.getItem().is(Items.GOAT_HORN) || drop.getItem().is(ModItems.MOUFLON_HORN));
        check(h,bodies.isEmpty(),"A ram cannot produce either horn item");
        check(h,goat.hurtServer(world,p.damageSources().playerAttack(p),1000),"The goat was killed");
        var corpse = world.getEntitiesOfClass(CarcassEntity.class, goat.getBoundingBox().inflate(3),
            body->goat.getUUID().equals(body.source())).getFirst();
        check(h,corpse.countItem(Items.GOAT_HORN)==0 && corpse.countItem(ModItems.MOUFLON_HORN)==0
            && !corpse.getItem(0).isEmpty(),"A goat carcass still supplies meat and has no horns");

        var oldHelmet = new ItemStack(Items.IRON_HELMET);
        oldHelmet.set(ModComponents.HELMET_HORNS,"goat");
        oldHelmet.setDamageValue(16);
        check(h, HelmetHorns.kind(oldHelmet).equals("mouflon") && !HelmetHorns.eligible(oldHelmet)
            && oldHelmet.getDamageValue()==16, "Older decorated helmets display the new horns and keep their wear");
        corpse.discard();
        goat.discard();
        h.succeed();
    }

    @GameTest
    public void mouflonYieldsAHornPairAndTheGroupedRecipeKeepsHelmetData(GameTestHelper h) {
        var p = Molar2812GameTests.player(h);
        var world = h.getLevel();
        var animal = dev.primitivesurvival.entities.Wildlife.TYPES.get("mouflon").create(world,EntitySpawnReason.COMMAND);
        animal.setPos(p.getX()+1,p.getY(),p.getZ());
        animal.setNoAi(true);
        world.addFreshEntity(animal);
        check(h,animal.hurtServer(world,p.damageSources().playerAttack(p),1000),"The mouflon was killed");
        var corpse = world.getEntitiesOfClass(CarcassEntity.class,animal.getBoundingBox().inflate(3),
            body->animal.getUUID().equals(body.source())).getFirst();
        var saved = Mercenary288Cases.reload(corpse);
        check(h,saved.countItem(ModItems.MOUFLON_HORN)==2 && !saved.getItem(3).has(DataComponents.INSTRUMENT)
            && saved.getItem(0).is(Items.MUTTON),"Saved adult mouflon carcass produces two passive horns and mutton");
        p.getInventory().add(saved.getItem(3).copy());
        var helmet = new ItemStack(Items.IRON_HELMET);
        helmet.setDamageValue(17);
        helmet.set(DataComponents.CUSTOM_NAME,Component.literal("Field helmet"));
        p.getInventory().add(helmet);
        p.getInventory().add(new ItemStack(ModItems.RESIN));
        saved.discard();
        corpse.discard();
        animal.discard();

        String grouped = P+"helmet_horns/aurochs";
        String mouflonRecipe = P+"helmet_horns/mouflon";
        check(h, RecipeCatalog.bookEntries().filter(e->HelmetHorns.operation(e.getValue())).count()==1,
            "Only one horn-decoration entry is displayed");
        var book = dev.primitivesurvival.tutorial.TutorialRooms.bookRow(p,grouped,grouped);
        List<String> horns = List.of(P+"aurochs_horn",P+"antler",P+"mouflon_horn");
        for (int i=0;i<3;i++) {
            var row = RecipeBookPresentation.displayVariant(book,i*20L);
            check(h, RecipeBookPresentation.ingredientItem(row,3,i*20L).equals(horns.get(i))
                && RecipeBookPresentation.ingredientItem(row,5,i*20L).equals(horns.get(i)), "The two ghost horns advance as matching pairs");
            check(h, !RecipeBookPresentation.ingredientChoices(row,4).contains(P+"meteoric_iron_helmet"),
                "Cycling the decoration previews keeps unlearned meteoric helmets hidden");
        }
        check(h, HandCrafting.select(p,grouped).isEmpty() && HandCrafting.selected(p).equals(mouflonRecipe),
            "The single recipe entry splits the available pair of mouflon horns across the two sides");
        var grid = p.inventoryMenu.getCraftSlots();
        var otherHorn = grid.getItem(5).copy();
        grid.setItem(5,new ItemStack(Archery.HORN));
        HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Mixed horns are rejected");
        grid.setItem(5,otherHorn);
        check(h, HandCrafting.craft(p,mouflonRecipe,1,Map.of(),false).equals("crafted:1") && grid.isEmpty(),
            "Two mouflon horns and the helmet make exactly one decorated helmet");
        var finished = p.inventoryMenu.getCarried();
        check(h, "mouflon".equals(finished.get(ModComponents.HELMET_HORNS))
            && finished.getDamageValue()==17 && finished.getHoverName().getString().equals("Field helmet"),
            "Mouflon decoration retains helmet damage and custom name");
        h.succeed();
    }
}
