package dev.primitivesurvival.crafting;

import com.google.gson.JsonObject;
import dev.primitivesurvival.brewing.BrewingMenu;
import dev.primitivesurvival.furnace.PrimitiveFurnaceMenu;
import dev.primitivesurvival.metallurgy.FacilityMenu;
import dev.primitivesurvival.network.HandPayloads;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import java.lang.ref.WeakReference;
import net.minecraft.world.item.ItemStack;

/** Only the clicked recipe needs a live count. Keep its preview local to the current menu. */
final class RecipePreview {
    private static final Map<ServerPlayer, RecipePreview> OPEN = new WeakHashMap<>();
    private final WeakReference<AbstractContainerMenu> menu;
    private final String group;
    private final String id;
    private final JsonObject row;
    private final CraftingEngine.Recipe recipe;
    private final List<ItemStack> previous = new ArrayList<>();
    private RecipeLayout.Preview last;

    private RecipePreview(AbstractContainerMenu menu, String group, String id, JsonObject row) {
        this.menu = new WeakReference<>(menu);
        this.group = group;
        this.id = id;
        this.row = row;
        this.recipe = RecipeCatalog.resolve(id, row, true);
    }

    static void select(ServerPlayer player, JsonObject request) {
        if (!request.has("menu") || request.get("menu").getAsInt() != player.containerMenu.containerId) return;
        if (!request.has("select") && request.has("browse_revision") && request.get("browse_revision").getAsString().isEmpty())
            OPEN.remove(player);
        if (!request.has("select")) return;
        OPEN.remove(player);
        String group = request.get("select").getAsString();
        String id = request.has("variant") ? request.get("variant").getAsString() : group;
        if (!RecipeCatalog.bookVariants(group).contains(id) || !RecipeKnowledge.known(player).contains(id)
            || !RecipeKnowledge.bookVisible(player, id) || !dev.primitivesurvival.tutorial.TutorialRooms.recipeVisible(player,id)) return;
        var row = RecipeCatalog.forLevel(player.level()).get(id);
        var menu = player.containerMenu;
        if (menu instanceof FacilityMenu hearth) {
            if (!hearth.facility.supports(row)) return;
            row = hearth.facility.layout(row);
        } else if (menu instanceof BrewingMenu brewing) {
            if (!brewing.station().equals(row.get("station").getAsString())) return;
        } else if (menu instanceof PrimitiveFurnaceMenu) {
            if (!row.get("station").getAsString().equals("furnace")) return;
        } else if (menu != player.inventoryMenu || !row.get("station").getAsString().equals("hand")) return;
        OPEN.put(player, new RecipePreview(menu, group, id, row));
        refresh(player);
    }

    static void refresh(ServerPlayer player) {
        var preview = OPEN.get(player);
        if (preview == null) return;
        if (player.containerMenu != preview.menu.get() || player.isSpectator() || !player.isAlive()
            || !player.containerMenu.stillValid(player) || !RecipeKnowledge.bookVisible(player, preview.id)) {
            OPEN.remove(player);
            return;
        }
        preview.update(player);
    }

    private void update(ServerPlayer player) {
        var menu = player.containerMenu;
        var supplies = new ArrayList<ItemStack>();
        if (menu == player.inventoryMenu) {
            supplies.addAll(player.inventoryMenu.getCraftSlots().getItems());
        } else {
            int size = menu instanceof PrimitiveFurnaceMenu ? 1 : 9;
            for (int i = 0; i < size; i++) supplies.add(menu.getSlot(i).getItem());
        }
        for (int i = 0; i < 36; i++) supplies.add(player.getInventory().getItem(i));
        supplies.addAll(MaterialPouch.get(player).items);
        if (menu == player.inventoryMenu || menu instanceof FacilityMenu) supplies.add(player.getOffhandItem());
        if (ItemStack.listMatches(previous, supplies)) return;
        previous.clear();
        for (var stack : supplies) previous.add(stack.copy());
        var current = RecipeLayout.preview(row, recipe, supplies);
        if (current.equals(last)) return;
        last = current;
        var message = new JsonObject();
        message.addProperty("menu", menu.containerId);
        message.addProperty("preview", group);
        message.addProperty("variant", id);
        message.addProperty("option", current.option());
        message.addProperty("missing", current.missing());
        ServerPlayNetworking.send(player, new HandPayloads.Sync(message.toString()));
    }
}
