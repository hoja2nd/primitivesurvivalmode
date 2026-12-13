package dev.primitivesurvival;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

public final class TestingRules {
    // Server-thread only, per player and connection; deliberately never written to a world.
    private static final Map<MinecraftServer, Set<UUID>> NATURAL_HUNGER = new WeakHashMap<>();
    public static boolean testProfile() { return System.getProperty("primitive.profile") != null; }
    public static boolean naturalHunger(ServerPlayer player) {
        return testProfile() && NATURAL_HUNGER.getOrDefault(player.level().getServer(), Set.of()).contains(player.getUUID());
    }
    public static void setNaturalHunger(ServerPlayer player, boolean enabled) {
        var players = NATURAL_HUNGER.computeIfAbsent(player.level().getServer(), server -> new HashSet<>());
        if (enabled) players.add(player.getUUID());
        else { players.remove(player.getUUID()); hunger(player); }
    }
    public static void hunger(ServerPlayer player) {
        player.getFoodData().setFoodLevel(18);
        player.getFoodData().setSaturation(0);
        ((dev.primitivesurvival.mixin.FoodDataAccessor)player.getFoodData()).primitive$exhaustion(0);
    }
    public static void initialize() {
        ServerLifecycleEvents.SERVER_STOPPED.register(NATURAL_HUNGER::remove);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var players = NATURAL_HUNGER.get(server);
            if (players != null) players.remove(handler.player.getUUID());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (testProfile()) server.getPlayerList().getPlayers().forEach(player -> {
                if (!naturalHunger(player)) hunger(player);
            });
        });
    }
}
