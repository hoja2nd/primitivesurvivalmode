package dev.primitivesurvival.combat;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModItems;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public final class PoisonArrows {
    public static final int DOSES = 8;

    private PoisonArrows() {}

    public static Item registerBowl() {
        var id = Identifier.parse("primitive_survival:poison_bowl");
        var properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).durability(DOSES);
        return Registry.register(BuiltInRegistries.ITEM, id, new Item(properties) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                        Consumer<Component> lines, TooltipFlag flags) {
                lines.accept(Component.translatable("primitive.poison_bowl.doses", remaining(stack), DOSES));
            }
        });
    }

    private static int remaining(ItemStack bowl) {
        return Math.max(0, DOSES - bowl.getDamageValue());
    }

    public static boolean validMaterial(JsonObject recipe, ItemStack stack) {
        return !recipe.has("poison_doses") || !stack.is(ModItems.POISON_BOWL)
            || remaining(stack) >= recipe.get("poison_doses").getAsInt();
    }

    public static void returnBowl(JsonObject recipe, Container grid, List<ItemStack> replacement) {
        if (!recipe.has("poison_doses")) return;
        int doses = recipe.get("poison_doses").getAsInt();
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            var original = grid.getItem(slot);
            if (!original.is(ModItems.POISON_BOWL) || !replacement.get(slot).isEmpty()) continue;
            var bowl = new ItemStack(ModItems.FIRED_BOWL);
            if (remaining(original) > doses) {
                bowl = original.copy();
                bowl.setDamageValue(original.getDamageValue() + doses);
            }
            replacement.set(slot, bowl);
            return;
        }
    }
}
