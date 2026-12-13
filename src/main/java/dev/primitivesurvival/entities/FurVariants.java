package dev.primitivesurvival.entities;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.storage.ValueInput;

/** An individual coat persists through chunk saves and is copied to the carcass visual. */
public final class FurVariants {
    public static final String SILVER_FOX = "silver_fox";
    public static final String WHITE_TIGER = "white_tiger";
    private static final String EGG_COAT = "PrimitiveSpawnEggCoat";
    private static final AttachmentType<String> COAT = AttachmentRegistry.create(
        Identifier.parse("primitive_survival:wildlife_coat"),
        builder -> builder.persistent(Codec.STRING).syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));

    public static void initialize() {}

    static void registerSpawnEggs() {
        registerSpawnEgg(SILVER_FOX, EntityTypes.FOX);
        registerSpawnEgg(WHITE_TIGER, Wildlife.TYPES.get("tiger"));
    }

    private static void registerSpawnEgg(String coat, EntityType<?> type) {
        var id = Identifier.fromNamespaceAndPath("primitive_survival", coat + "_spawn_egg");
        var tag = new CompoundTag();
        tag.putString(EGG_COAT, coat);
        Registry.register(BuiltInRegistries.ITEM, id, new SpawnEggItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id))
            .component(DataComponents.ENTITY_DATA, TypedEntityData.of(type, tag))));
    }

    public static void fromSpawnEgg(Entity entity, DataComponentGetter components) {
        var data = components.get(DataComponents.ENTITY_DATA);
        if (data != null && data.type() == entity.getType()) {
            applySpawnEggCoat(entity, data.copyTagWithoutId().getStringOr(EGG_COAT, ""));
        }
    }

    public static void fromSpawnEgg(Entity entity, ValueInput input) {
        applySpawnEggCoat(entity, input.getStringOr(EGG_COAT, ""));
    }

    private static void applySpawnEggCoat(Entity entity, String coat) {
        if (coat.equals(SILVER_FOX) && entity instanceof Fox fox) {
            fox.setComponent(DataComponents.FOX_VARIANT, Fox.Variant.RED);
        }
        if (!coat.isEmpty()) setCoat(entity, coat);
    }

    public static String coat(Entity animal) {
        return animal.getAttachedOrElse(COAT, "");
    }

    public static void setCoat(Entity animal, String variant) {
        if (variant.equals(SILVER_FOX) && animal instanceof Fox fox && fox.getVariant() == Fox.Variant.RED
            || variant.equals(WHITE_TIGER) && animal instanceof WildAnimal wild && wild.species().equals("tiger")) {
            animal.setAttached(COAT, variant);
        }
    }

    public static void onSpawn(Entity animal, EntitySpawnReason reason) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return;
        if (animal instanceof Fox fox && fox.getVariant() == Fox.Variant.RED && fox.getRandom().nextInt(48) == 0) {
            setCoat(fox, SILVER_FOX);
        } else if (animal instanceof WildAnimal wild && wild.species().equals("tiger") && wild.getRandom().nextInt(20) == 0) {
            setCoat(wild, WHITE_TIGER);
        }
    }

    private FurVariants() {}
}
