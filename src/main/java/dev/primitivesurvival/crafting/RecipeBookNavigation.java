package dev.primitivesurvival.crafting;

import com.google.gson.*;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import dev.primitivesurvival.network.HandPayloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Read-only, known recipe catalog. Sent once per book or catalog/discovery revision. */
public final class RecipeBookNavigation {
    private record Snapshot(Object catalog,Set<String> known,String revision,JsonArray rows){}
    private static final Map<ServerPlayer,Snapshot> CACHE=new WeakHashMap<>();
    private static long sequence;
    public static void sync(ServerPlayer player,JsonObject request){
        if(!request.has("browse_revision")||!request.has("menu")||request.get("menu").getAsInt()!=player.containerMenu.containerId)return;
        RecipeKnowledge.discover(player);
        var catalog=RecipeCatalog.forLevel(player.level());var known=RecipeKnowledge.known(player);var cached=CACHE.get(player);
        if(cached==null||cached.catalog!=catalog||cached.known!=known){
            var rows=new JsonArray();
            RecipeCatalog.bookEntries().filter(e->known.contains(e.getKey())).filter(e->{var row=e.getValue();return
                !row.get("station").getAsString().matches("furnace|retired")&&!(row.has("legacy")&&row.get("legacy").getAsBoolean());}).forEach(e->{
                String active = RecipeKnowledge.visibleVariant(player, e.getKey(), e.getKey());
                if (active.isEmpty()) return;
                var row=dev.primitivesurvival.tutorial.TutorialRooms.bookRow(player,e.getKey(),active);row.addProperty("available",false);
                rows.add(row);
            });
            cached=new Snapshot(catalog,known,Long.toString(++sequence),rows);CACHE.put(player,cached);
        }
        if(cached.revision.equals(request.get("browse_revision").getAsString()))return;
        var message=new JsonObject();message.addProperty("menu",player.containerMenu.containerId);
        message.addProperty("browse_revision",cached.revision);message.add("browse_recipes",cached.rows);
        String json=message.toString();if(json.length()>1048576)throw new IllegalStateException("Navigation catalog sync limit exceeded");
        ServerPlayNetworking.send(player,new HandPayloads.Sync(json));
    }
}
