package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.carcass.CarcassAppearance;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassMenu;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.crafting.RecipeBookPresentation;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.entities.FurVariants;
import dev.primitivesurvival.entities.Wildlife;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.equipment.TrophyFurs;
import dev.primitivesurvival.equipment.TrophyFurs.Fur;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class TrophyFursGameTests {
    private record AnimalFur(EntityType<? extends Animal> type, String coat, Item material) {}
    private record FoxMouthRoll(float odds, boolean foot, Item expected) {}

    private static void check(GameTestHelper h, boolean pass, String what) {
        h.assertTrue(pass, Component.literal(what));
    }

    @GameTest public void foxSpawnMouthRollExcludesUnavailableSurvivalItems(GameTestHelper h) {
        var world = h.getLevel();
        var difficulty = world.getCurrentDifficultyAt(h.absolutePos(net.minecraft.core.BlockPos.ZERO));
        var fox = EntityTypes.FOX.create(world, EntitySpawnReason.NATURAL);
        try {
            var equip = Fox.class.getDeclaredMethod("populateDefaultEquipmentSlots", RandomSource.class, DifficultyInstance.class);
            equip.setAccessible(true);
            var rolls = List.of(new FoxMouthRoll(.01F, false, Items.EMERALD), new FoxMouthRoll(.1F, false, Items.EGG),
                new FoxMouthRoll(.3F, true, Items.AIR), new FoxMouthRoll(.3F, false, Items.RABBIT_HIDE),
                new FoxMouthRoll(.5F, false, Items.AIR), new FoxMouthRoll(.7F, false, Items.LEATHER),
                new FoxMouthRoll(.9F, false, Items.FEATHER));
            for (var roll : rolls) {
                fox.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                var rng = new LegacyRandomSource(0) {
                    private boolean first = true;

                    @Override public float nextFloat() {
                        if (!first) return roll.odds();
                        first = false;
                        return .1F;
                    }

                    @Override public boolean nextBoolean() { return roll.foot(); }
                };
                equip.invoke(fox, rng, difficulty);
                var mouth = fox.getMainHandItem();
                check(h, roll.expected() == Items.AIR ? mouth.isEmpty() : mouth.is(roll.expected()),
                    "A native fox equipment roll produces " + roll.expected());
            }
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
        h.succeed();
    }

    @GameTest public void dedicatedEggsGuaranteeCoatsAcrossNativeSpawnPaths(GameTestHelper h) {
        var world = h.getLevel();
        var player = (ServerPlayer)h.makeMockServerPlayer(GameType.CREATIVE);
        var origin = h.absolutePos(new net.minecraft.core.BlockPos(1,2,1));
        Map<String,EntityType<? extends Animal>> variants = Map.of(
            FurVariants.SILVER_FOX, EntityTypes.FOX, FurVariants.WHITE_TIGER, Wildlife.TYPES.get("tiger"));
        for (var variant : variants.entrySet()) {
            var type = variant.getValue();
            var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("primitive_survival", variant.getKey() + "_spawn_egg"));
            var stack = new ItemStack(item);
            check(h, item instanceof SpawnEggItem && SpawnEggItem.spawnsEntity(stack, type)
                && dev.primitivesurvival.CreativeCatalog.entries().stream().anyMatch(entry -> entry.is(item)),
                "The dedicated egg registers the native species and is visible in the creative catalog");
            var actor = type.spawn(world, stack, player, origin, EntitySpawnReason.SPAWN_ITEM_USE, false, false);
            check(h, actor != null && FurVariants.coat(actor).equals(variant.getKey()), "A native egg spawns the exact coat");
            var dispensed = type.spawn(world, stack, null, origin, EntitySpawnReason.DISPENSER, false, false);
            check(h, dispensed != null && FurVariants.coat(dispensed).equals(variant.getKey()), "A dispenser spawns the exact coat");
            var child = SpawnEggItem.spawnOffspringFromSpawnEgg(player, actor, type, world,
                Vec3.atBottomCenterOf(origin), stack.copy()).orElseThrow();
            check(h, child.isBaby() && FurVariants.coat(child).equals(variant.getKey()), "Native egg offspring retain the guaranteed coat");
            if (child instanceof Fox fox) check(h, fox.getVariant() == Fox.Variant.RED, "Silver uses the red fox model even when spawned from an egg");
            var plain = new ItemStack(type == EntityTypes.FOX ? Items.FOX_SPAWN_EGG : Wildlife.EGGS.get("tiger"));
            var normal = type.spawn(world, plain, player, origin, EntitySpawnReason.SPAWN_ITEM_USE, false, false);
            check(h, normal != null && FurVariants.coat(normal).isEmpty(), "An ordinary egg still passes through the native coat path");
            actor.discard();
            child.discard();
            dispensed.discard();
            normal.discard();
        }
        h.succeed();
    }

    @GameTest public void adultCarcassesYieldTheExactFurAndPreserveRareAppearance(GameTestHelper h) {
        var world = h.getLevel();
        var species = List.of(
            new AnimalFur(EntityTypes.FOX, "", Fur.RED_FOX.material()),
            new AnimalFur(EntityTypes.FOX, FurVariants.SILVER_FOX, Fur.SILVER_FOX.material()),
            new AnimalFur(EntityTypes.FOX, "", Fur.SNOW_FOX.material()),
            new AnimalFur(Wildlife.TYPES.get("bear"), "", Fur.GRIZZLY.material()),
            new AnimalFur(EntityTypes.POLAR_BEAR, "", Fur.POLAR_BEAR.material()),
            new AnimalFur(EntityTypes.PANDA, "", Fur.PANDA.material()),
            new AnimalFur(Wildlife.TYPES.get("tiger"), "", Fur.TIGER.material()),
            new AnimalFur(Wildlife.TYPES.get("tiger"), FurVariants.WHITE_TIGER, Fur.WHITE_TIGER.material()));
        var player = (ServerPlayer) h.makeMockServerPlayer(GameType.SURVIVAL);
        var knife = new ItemStack(ModItems.IRON_KNIFE);
        player.setItemInHand(InteractionHand.MAIN_HAND, knife);
        player.setPos(h.absoluteVec(new Vec3(2,2,2)));
        for (var specimen : species) {
            var animal = specimen.type().create(world, EntitySpawnReason.COMMAND);
            boolean tiger = specimen.type() == Wildlife.TYPES.get("tiger");
            if (specimen.material() == Fur.SNOW_FOX.material()) {
                animal.setComponent(DataComponents.FOX_VARIANT, Fox.Variant.SNOW);
            }
            FurVariants.setCoat(animal, specimen.coat());
            animal.setBaby(true);
            check(h, TrophyFurs.forCarcass(animal).isEmpty(), "Baby trophies are absent: " + specimen.material());
            if (tiger) check(h, Math.abs(animal.getBbWidth() - .75) < .001, "Tiger cubs retain half adult width");
            animal.setBaby(false);
            if (tiger) check(h, Math.abs(animal.getScale() - 1.2) < .001 && Math.abs(animal.getBbWidth() - 1.5) < .001
                && Math.abs(animal.getBbHeight() - 1.776) < .001, "Both tiger coats receive a 20% larger adult hitbox");
            if (tiger) check(h, animal.getAmbientSoundInterval() == 240, "Tiger idle sound uses the longer interval");
            animal.setPos(player.position());
            animal.setNoAi(true);
            world.addFreshEntity(animal);
            if (!specimen.coat().isEmpty()) {
                var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
                animal.saveWithoutId(saved);
                var loaded = specimen.type().create(world, EntitySpawnReason.LOAD);
                loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), saved.buildResult()));
                check(h, FurVariants.coat(loaded).equals(specimen.coat()), "Rare coat survives disk serialization");
                var visual = specimen.type().create(world, EntitySpawnReason.LOAD);
                CarcassAppearance.apply(visual, CarcassAppearance.capture(animal));
                check(h, FurVariants.coat(visual).equals(specimen.coat()), "Carcass visual has the individual's coat");
            }
            if (specimen.coat().equals(FurVariants.WHITE_TIGER)) {
                var legacy = specimen.type().create(world, EntitySpawnReason.COMMAND);
                FurVariants.setCoat(legacy, specimen.coat());
                legacy.getAttribute(Attributes.SCALE).setBaseValue(1.0);
                legacy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(90.0);
                legacy.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(16.0);
                legacy.setHealth(45.0F);
                var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
                legacy.saveWithoutId(saved);
                var loaded = specimen.type().create(world, EntitySpawnReason.LOAD);
                loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), saved.buildResult()));
                check(h, Math.abs(loaded.getScale() - 1.2) < .001 && Math.abs(loaded.getBbWidth() - 1.5) < .001
                    && loaded.getHealth() == 20 && loaded.getMaxHealth() == 40
                    && loaded.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 10 && FurVariants.coat(loaded).equals(specimen.coat()),
                    "A saved tiger receives the new size and stats while retaining its health fraction and coat");
            }
            animal.hurtServer(world, animal.damageSources().playerAttack(player), 1000);
            var bodies = world.getEntitiesOfClass(CarcassEntity.class, animal.getBoundingBox().inflate(3),
                body -> animal.getUUID().equals(body.source()));
            check(h, bodies.size() == 1, "Death leaves one carcass: " + specimen.material());
            var body = bodies.getFirst();
            if (tiger) {
                var dimensions = body.getDefaultDimensions(Pose.STANDING);
                check(h, Math.abs(dimensions.width() - 1.776) < .001 && Math.abs(dimensions.height() - 1.54) < .001,
                    "The rotated tiger carcass bounds use the same species scale");
            }
            var trophy = body.getItem(TrophyFurs.CARCASS_SLOT);
            check(h, trophy.is(specimen.material()) && trophy.getCount() == 1, "Correct trophy: " + specimen.material());
            var menu = new CarcassMenu(11, player.getInventory(), body);
            int wear = knife.getDamageValue();
            check(h, menu.quickMoveStack(player, TrophyFurs.CARCASS_SLOT).is(specimen.material())
                && body.getItem(TrophyFurs.CARCASS_SLOT).isEmpty() && knife.getDamageValue() == wear + 1,
                "Trophy can be cut out exactly once");
            body.discard();
        }
        var snowy = EntityTypes.FOX.create(world, EntitySpawnReason.COMMAND);
        snowy.setComponent(DataComponents.FOX_VARIANT, Fox.Variant.SNOW);
        FurVariants.setCoat(snowy, FurVariants.SILVER_FOX);
        check(h, TrophyFurs.forCarcass(snowy).is(Fur.SNOW_FOX.material()) && FurVariants.coat(snowy).isEmpty(),
            "Snow foxes yield only native snow fox fur even if marked silver");
        h.succeed();
    }

    @GameTest public void handcraftMakesEightHatsAndDecoratesHelmetsWithoutLosingComponents(GameTestHelper h) {
        var player = (ServerPlayer) h.makeMockServerPlayer(GameType.SURVIVAL);
        var grid = player.inventoryMenu.getCraftSlots();
        var hats = new EnumMap<Fur, ItemStack>(Fur.class);
        String hatBookId = "primitive_survival:red_fox_hat";
        var hatRecipes = RecipeCatalog.bookVariants(hatBookId);
        var hatBook = RecipeCatalog.bookRow(hatBookId, hatBookId);
        check(h, hatRecipes.size() == Fur.values().length && RecipeCatalog.bookEntries()
                .filter(entry -> hatRecipes.contains(entry.getKey())).count() == 1,
            "All eight hat recipes appear in one recipe-book entry");
        for (var fur : Fur.values()) {
            String recipeId = "primitive_survival:" + fur.id() + "_hat";
            int index = hatRecipes.indexOf(recipeId);
            var option = RecipeBookPresentation.displayVariant(hatBook, index * 20L);
            check(h, index >= 0 && option.getAsJsonObject("result").get("item").getAsString().equals(recipeId),
                "The one hat entry shows its distinct result for " + fur.id());
            grid.setItem(6, new ItemStack(fur.material()));
            grid.setItem(2, new ItemStack(Items.STRING));
            HandCrafting.refresh(player);
            check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty(), "String cannot replace resin in a fur hat");
            grid.setItem(2, new ItemStack(ModItems.RESIN, 2));
            HandCrafting.refresh(player);
            check(h, HandCrafting.craft(player, recipeId, 1, Map.of(), false).equals("crafted:1"),
                "Actual hand crafting makes " + fur.id());
            var crafted = player.inventoryMenu.getCarried();
            check(h, crafted.is(fur.hat()) && crafted.get(DataComponents.EQUIPPABLE).slot() == EquipmentSlot.HEAD
                && TrophyFurs.appearance(crafted).equals(fur.id()) && !HelmetHorns.eligible(crafted),
                "Hat is an independently equippable item");
            check(h, grid.getItem(6).isEmpty() && grid.getItem(2).getCount() == 1, "Making a hat consumes one pelt and one resin");
            hats.put(fur, crafted.copy());
            grid.clearContent();
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        String bookId = "primitive_survival:helmet_horns/aurochs";
        var book = dev.primitivesurvival.tutorial.TutorialRooms.bookRow(player, bookId, bookId);
        check(h, RecipeCatalog.bookVariants(bookId).size() == 11 && RecipeCatalog.bookEntries().filter(
            entry -> TrophyFurs.operation(entry.getValue()) || HelmetHorns.operation(entry.getValue())).count() == 1,
            "All three horns and eight fur hats appear in one recipe-book entry");
        int variantIndex = 3;
        for (var fur : Fur.values()) {
            var helmet = new ItemStack(Items.IRON_HELMET);
            helmet.setDamageValue(17);
            helmet.set(DataComponents.CUSTOM_NAME, Component.literal("Camp helmet"));
            grid.setItem(0, helmet);
            grid.setItem(2, new ItemStack(fur.material()));
            grid.setItem(8, new ItemStack(ModItems.RESIN, 2));
            HandCrafting.refresh(player);
            String id = "primitive_survival:helmet_hide/" + fur.id();
            var option = RecipeBookPresentation.displayVariant(book, variantIndex++ * 20L);
            check(h, option.has("hide") && option.get("hide").getAsString().equals(fur.id())
                && option.getAsJsonArray("materials").get(1).getAsJsonObject().get("item").getAsString()
                    .equals("primitive_survival:" + fur.id() + "_hat"),
                "The grouped ghost preview shows the finished hat for " + fur.id());
            check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty()
                && !HandCrafting.craft(player, id, 1, Map.of(), false).startsWith("crafted"),
                "An unworked hide cannot decorate a helmet");
            grid.setItem(2, hats.get(fur));
            grid.setItem(8, ItemStack.EMPTY);
            HandCrafting.refresh(player);
            check(h, player.inventoryMenu.getResultSlot().getItem().isEmpty()
                && !HandCrafting.craft(player, id, 1, Map.of(), false).startsWith("crafted"),
                "A finished hat on a helmet still requires resin");
            grid.setItem(8, new ItemStack(ModItems.RESIN, 2));
            HandCrafting.refresh(player);
            check(h, HandCrafting.craft(player, id, 1, Map.of(), false).equals("crafted:1"), "Apply " + fur.id());
            check(h, grid.getItem(0).isEmpty() && grid.getItem(2).isEmpty()
                && grid.getItem(8).is(ModItems.RESIN) && grid.getItem(8).getCount() == 1,
                "A decoration consumes a helmet, the finished hat and one additional resin");
            grid.clearContent();
            var crafted = player.inventoryMenu.getCarried();
            var restored = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, crafted).getOrThrow()).getOrThrow();
            check(h, restored.is(Items.IRON_HELMET) && restored.getDamageValue() == 17
                && restored.getHoverName().getString().equals("Camp helmet") && TrophyFurs.hide(restored).equals(fur.id())
                && !HelmetHorns.eligible(restored), "Crafting preserves the real helmet and keeps one decoration");
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        h.succeed();
    }
}
