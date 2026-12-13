package dev.primitivesurvival.equipment;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.entities.FurVariants;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class TrophyFurs {
    public static final int CARCASS_SLOT = 6;

    public enum Fur {
        GRIZZLY("grizzly"), POLAR_BEAR("polar_bear"), PANDA("panda"), TIGER("tiger"), WHITE_TIGER("white_tiger"),
        RED_FOX("red_fox"), SILVER_FOX("silver_fox"), SNOW_FOX("snow_fox");

        private final String id;
        private final Item material;
        private final Item hat;

        Fur(String id) {
            this.id = id;
            this.material = item(id + (id.endsWith("fox") ? "_pelt" : "_head_hide"), new Item.Properties());
            this.hat = TrophyFurs.hat(id + "_hat");
        }

        public String id() { return id; }
        public Item material() { return material; }
        public Item hat() { return hat; }

        private static Fur byId(String id) {
            for (Fur fur : values()) if (fur.id.equals(id)) return fur;
            return null;
        }
    }

    public static void initialize() { Fur.values(); }

    private static Item item(String path, Item.Properties properties) {
        var id = Identifier.fromNamespaceAndPath("primitive_survival", path);
        return Registry.register(BuiltInRegistries.ITEM, id, new Item(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }

    private static Item hat(String path) {
        var asset = ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.parse("primitive_survival:fur_hat"));
        return item(path, new Item.Properties().stacksTo(1).component(DataComponents.EQUIPPABLE,
            Equippable.builder(EquipmentSlot.HEAD).setAsset(asset).setDamageOnHurt(false).build()));
    }

    public static ItemStack forCarcass(LivingEntity animal) {
        if (animal.isBaby()) return ItemStack.EMPTY;
        if (animal instanceof Fox fox) {
            if (fox.getVariant() == Fox.Variant.SNOW) return new ItemStack(Fur.SNOW_FOX.material());
            var fur = FurVariants.coat(fox).equals(FurVariants.SILVER_FOX) ? Fur.SILVER_FOX : Fur.RED_FOX;
            return new ItemStack(fur.material());
        }
        if (animal.getType() == EntityTypes.POLAR_BEAR) return new ItemStack(Fur.POLAR_BEAR.material());
        if (animal.getType() == EntityTypes.PANDA) return new ItemStack(Fur.PANDA.material());
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).toString()) {
            case "primitive_survival:bear" -> new ItemStack(Fur.GRIZZLY.material());
            case "primitive_survival:tiger" -> new ItemStack((FurVariants.coat(animal).equals(FurVariants.WHITE_TIGER)
                ? Fur.WHITE_TIGER : Fur.TIGER).material());
            default -> ItemStack.EMPTY;
        };
    }

    public static String appearance(ItemStack headwear) {
        for (Fur fur : Fur.values()) if (headwear.is(fur.hat())) return fur.id();
        return hide(headwear);
    }

    public static String hide(ItemStack helmet) {
        if (!helmet.has(ModComponents.HELMET_HIDE)) return "";
        var fur = Fur.byId(helmet.getOrDefault(ModComponents.HELMET_HIDE, ""));
        return fur == null ? "" : fur.id();
    }

    public static boolean operation(JsonObject row) {
        return row.has("operation") && row.get("operation").getAsString().equals("helmet_hide");
    }

    public static boolean validMaterial(JsonObject row, ItemStack stack) {
        if (!operation(row) || stack.isEmpty() || stack.is(ModItems.RESIN) || HelmetHorns.eligible(stack)) return true;
        var fur = Fur.byId(row.get("hide").getAsString());
        return fur != null && stack.is(fur.hat());
    }

    public static ItemStack output(JsonObject row, Container grid) {
        var fur = Fur.byId(row.get("hide").getAsString());
        if (fur == null) return ItemStack.EMPTY;
        ItemStack helmet = ItemStack.EMPTY;
        boolean hasHat = false;
        boolean hasResin = false;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            var stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(fur.hat()) && !hasHat) hasHat = true;
            else if (stack.is(ModItems.RESIN) && !hasResin) hasResin = true;
            else if (helmet.isEmpty() && HelmetHorns.eligible(stack)) helmet = stack;
            else return ItemStack.EMPTY;
        }
        if (helmet.isEmpty() || !hasHat || !hasResin) return ItemStack.EMPTY;
        var decorated = helmet.copyWithCount(1);
        decorated.set(ModComponents.HELMET_HIDE, fur.id());
        return decorated;
    }

    public static String craft(ServerPlayer player, JsonObject row, boolean quickMove) {
        var grid = player.inventoryMenu.getCraftSlots();
        var decorated = output(row, grid);
        if (decorated.isEmpty() || !RecipeLessons.allowsMaterial(player, row, decorated)) return "wrong_layout";
        int[] slots = java.util.stream.IntStream.range(0, grid.getContainerSize())
            .filter(i -> !grid.getItem(i).isEmpty()).toArray();
        return HandCrafting.commitSingleGridResult(player, decorated, quickMove, slots);
    }

    private TrophyFurs() {}
}
