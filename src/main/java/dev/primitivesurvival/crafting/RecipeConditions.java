package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;

public final class RecipeConditions {
    public static String check(ServerPlayer player, JsonObject recipe) {
        if (recipe.has("conditions")) for(var condition : recipe.getAsJsonArray("conditions")) {
            if (condition.getAsString().equals("shallow_water") && (!player.isInWater() || player.isUnderWater())) return "need_shallow_water";
        }
        return "";
    }
}
