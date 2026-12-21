package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import dev.primitivesurvival.records.ClayTablets;
import dev.primitivesurvival.tribes.TribeNpc;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Each inscription teaches a group of recipes to anyone who reads it. */
public enum RecipeLessons {
    // Bitmap slots only. These groups do not encode alphabetic text.
    NETHERITE("netherite_casting", 30, """
        QBVZ  JRM
        FUD   PD
        K  Y  GAH
        XLMV  PA

        CCCC NNNN
        K  Y  GAH
        EW    ST
        """),
    NETHER_FLASK("nether_flask", 30, """
        nether flask
        potent sulfur
        diamond
        mercury bottle
        down the middle
        """),
    HORN_BOW("horn_bow", 8, """
        horn bow
        two aurochs horns
        top and bottom
        resin in the heart
        rope at the left
        """),
    LANTERN("lantern", 6, """
        bronze lantern
        six bronze pieces
        top and bottom
        glass in the heart
        rope at the left
        """),
    METEORIC_IRON("meteoric_iron", 24, """
        meteoric iron
        heat the meteor
        in a large hearth
        iron axe and
        iron hammer
        split it into
        sixteen pieces
        """);

    public final String id;
    public final int price;
    public final String inscription;

    RecipeLessons(String id, int price, String inscription) {
        this.id = id;
        this.price = price;
        this.inscription = inscription.strip();
    }

    public boolean soldBy(TribeNpc seller) {
        if (this == NETHERITE) return false;
        if (this == NETHER_FLASK) return !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(seller.level()) && seller.pale() && !seller.barbarian()
            && Math.floorMod(seller.getUUID().hashCode(),20) == 0;
        return !seller.barbarian() && seller.pale() == (this == METEORIC_IRON);
    }

    public ItemStack tablet() {
        if (this == NETHERITE) return new ItemStack(ClayTablets.GOLD);
        var tablet = ClayTablets.glyphRecord(List.of(inscription));
        tablet.set(ModComponents.TABLET_LESSON, id);
        tablet.set(DataComponents.ITEM_NAME, Component.translatable("primitive.trade.lesson." + id));
        return tablet;
    }

    public static RecipeLessons onTablet(ItemStack stack) {
        var id = stack.get(ModComponents.TABLET_LESSON);
        if (id == null || !ClayTablets.is(stack)) return null;
        var state = ClayTablets.state(stack);
        if (!state.fired() || !state.glyphs()) return null;
        for (var lesson : values()) if (lesson.id.equals(id)) return lesson;
        return null;
    }

    public static void read(ServerPlayer player, ItemStack tablet) {
        var lesson = onTablet(tablet);
        if ((lesson==NETHER_FLASK || lesson==NETHERITE) && dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(player.level()))return;
        if (lesson == null || !player.isAlive() || player.isSpectator() || RecipeKnowledge.hasLesson(player, lesson)) return;
        RecipeKnowledge.learn(player, lesson);
        HandCrafting.refresh(player);
        player.inventoryMenu.broadcastChanges();
        player.sendSystemMessage(Component.translatable("primitive.tablet.lesson_learned", tablet.getHoverName()));
    }

    public static RecipeLessons required(String recipe) {
        return switch (recipe) {
            case "primitive_survival:netherite_scrap", "primitive_survival:netherite_ingot" -> NETHERITE;
            case "primitive_survival:nether_flask" -> NETHER_FLASK;
            case "primitive_survival:archery/horn_bow" -> HORN_BOW;
            case "primitive_survival:bronze_lantern",
                "primitive_survival:light_lantern_ember", "primitive_survival:light_lantern_flame" -> LANTERN;
            default -> recipe.startsWith("primitive_survival:meteoric_iron/") ||
                recipe.startsWith("primitive_survival:meteoric_iron_") ||
                recipe.startsWith("primitive_survival:sharpening/primitive_survival/meteoric_iron_") ||
                recipe.equals("primitive_survival:weapons/meteoric_iron_longsword") ? METEORIC_IRON : null;
        };
    }

    public static boolean allowsMaterial(ServerPlayer player, JsonObject row, ItemStack stack) {
        return !(HelmetHorns.operation(row) || dev.primitivesurvival.equipment.TrophyFurs.operation(row)) || !MeteoricFinish.gear(stack) ||
            RecipeKnowledge.hasLesson(player, METEORIC_IRON);
    }
}
