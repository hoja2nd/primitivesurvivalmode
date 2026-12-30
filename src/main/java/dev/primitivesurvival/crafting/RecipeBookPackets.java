package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.primitivesurvival.brewing.BrewingBlockEntity;
import dev.primitivesurvival.brewing.BrewingMenu;
import dev.primitivesurvival.furnace.PrimitiveFurnaceMenu;
import dev.primitivesurvival.metallurgy.Facilities;
import dev.primitivesurvival.metallurgy.FacilityMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;

/** The same menu address scopes selections, catalog updates and live previews. */
public final class RecipeBookPackets {
    private RecipeBookPackets() {}

    public static String station(AbstractContainerMenu menu) {
        return switch (menu) {
            case FacilityMenu hearth when hearth.station() == Facilities.SMALL || hearth.station() == Facilities.LARGE ->
                hearth.stationName();
            case BrewingMenu brewing -> brewing.station();
            case PrimitiveFurnaceMenu furnace -> "furnace";
            case InventoryMenu inventory -> "hand";
            default -> "";
        };
    }

    public static JsonObject message(AbstractContainerMenu menu) {
        var message = new JsonObject();
        message.addProperty("menu", menu.containerId);
        message.addProperty("station", station(menu));
        return message;
    }

    public static boolean matches(AbstractContainerMenu menu, JsonObject message) {
        var id = message.get("menu");
        var type = message.get("station");
        if (id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isNumber()
            || type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) return false;
        String station = station(menu);
        if (station.isEmpty() || !station.equals(type.getAsString())) return false;
        try {
            return id.getAsBigDecimal().intValueExact() == menu.containerId;
        } catch (NumberFormatException | ArithmeticException invalid) {
            return false;
        }
    }

    public static boolean validRequest(ServerPlayer player, JsonObject request) {
        var menu = player.containerMenu;
        if (!player.isAlive() || player.isSpectator() || !matches(menu, request) || !menu.stillValid(player)) return false;
        if (!flagMatches(request, "facility", menu instanceof FacilityMenu)
            || !flagMatches(request, "brewing", menu instanceof BrewingMenu)
            || !flagMatches(request, "furnace", menu instanceof PrimitiveFurnaceMenu)) return false;
        return switch (menu) {
            case FacilityMenu hearth -> hearth.facility != null && !hearth.facility.isRemoved();
            case BrewingMenu brewing -> brewing.contents instanceof BrewingBlockEntity be && !be.isRemoved();
            case PrimitiveFurnaceMenu furnace -> furnace.furnace() != null && !furnace.furnace().isRemoved();
            default -> menu == player.inventoryMenu;
        };
    }

    private static boolean flagMatches(JsonObject request, String flag, boolean expected) {
        return expected ? new JsonPrimitive(true).equals(request.get(flag)) : !request.has(flag);
    }
}
