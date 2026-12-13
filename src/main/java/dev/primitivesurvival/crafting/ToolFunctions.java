package dev.primitivesurvival.crafting;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;

public final class ToolFunctions {
    public static Set<String> of(ItemStack stack) {
        var functions = stack.typeHolder().tags().map(tag -> tag.location())
            .filter(id -> id.getNamespace().equals("primitive_survival") && id.getPath().startsWith("tools/"))
            .map(id -> id.getPath().substring("tools/".length()))
            .filter(name -> !name.equals("ignition") || !dev.primitivesurvival.fire.Torches.is(stack) || dev.primitivesurvival.fire.Torches.ignition(stack,dev.primitivesurvival.fire.LightingClock.now()))
            .filter(name -> !name.equals("ignition") || !dev.primitivesurvival.fire.Lanterns.is(stack) || dev.primitivesurvival.fire.Lanterns.burning(stack,dev.primitivesurvival.fire.LightingClock.now()))
            .filter(name -> !name.equals("break_after_use") && !name.equals("stone_hammer")).collect(Collectors.toSet());
        if (functions.contains("hammer") && stack.typeHolder().tags().anyMatch(tag -> tag.location().toString().equals("primitive_survival:materials/stone")))
            functions.add("stone_hammer");
        return Set.copyOf(functions);
    }
    public static boolean fragile(ItemStack stack) {
        return stack.typeHolder().tags().anyMatch(tag -> tag.location().toString().equals("primitive_survival:tools/break_after_use"));
    }
}
