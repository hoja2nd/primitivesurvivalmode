package dev.primitivesurvival;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

public final class Embers {
    public static final int LIFETIME = 400;
    private static final java.util.Map<ServerLevel, java.util.Set<net.minecraft.world.Container>> CONTAINERS = new java.util.concurrent.ConcurrentHashMap<>();
    public static boolean is(ItemStack stack) { return stack.is(ModItems.EMBER); }
    public static void resume(ItemStack stack, ServerLevel level) {
        if (is(stack)) { stack.setDamageValue(0); stack.set(ModComponents.EMBER_DEADLINE, level.getGameTime() + LIFETIME); }
    }
    public static void maintain(ItemStack stack) {
        if (is(stack)) { stack.remove(ModComponents.EMBER_DEADLINE); stack.setDamageValue(0); }
    }
    public static void tick(ItemStack stack, ServerLevel level) {
        ToolWear.normalize(stack);
        if (!is(stack)) return;
        if (!stack.has(ModComponents.EMBER_DEADLINE)) resume(stack, level);
        long left = stack.get(ModComponents.EMBER_DEADLINE) - level.getGameTime();
        if (left <= 0) stack.setCount(0); else stack.setDamageValue((int)Math.max(0, LIFETIME - left));
    }
    public static void initialize() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
            if(entity instanceof net.minecraft.world.Container container && !(entity instanceof net.minecraft.world.level.block.entity.FurnaceBlockEntity) && !(entity instanceof dev.primitivesurvival.metallurgy.FacilityBlockEntity))
                CONTAINERS.computeIfAbsent(level, ignored -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(container);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
            var containers = CONTAINERS.get(level); if(containers != null) containers.remove(entity);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> CONTAINERS.clear());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            CONTAINERS.forEach((level, containers) -> new java.util.ArrayList<>(containers).forEach(container -> {
                // Opening a generated loot container must remain the player's action.
                if(container instanceof net.minecraft.world.RandomizableContainer randomizable && randomizable.getLootTable() != null) return;
                boolean changed = false;
                for(int i = 0; i < container.getContainerSize(); i++) {
                    var stack=container.getItem(i);changed|=ToolWear.normalize(stack);
                    if(is(stack)){tick(stack, level); changed = true;}
                }
                if(changed) container.setChanged();
            }));
            for(var player : server.getPlayerList().getPlayers()) {
                for(int i = 0; i < player.getInventory().getContainerSize(); i++) tick(player.getInventory().getItem(i), player.level());
                for(int i = 0; i < 54; i++) tick(dev.primitivesurvival.storage.MaterialPouch.get(player).getItem(i), player.level());
                for(int i = 0; i < 9; i++) tick(player.inventoryMenu.getCraftSlots().getItem(i), player.level());
                for(var slot : player.containerMenu.slots) if(!(slot.container instanceof net.minecraft.world.level.block.entity.FurnaceBlockEntity) && !(slot.container instanceof dev.primitivesurvival.metallurgy.FacilityBlockEntity))
                    tick(slot.getItem(), player.level());
                tick(player.containerMenu.getCarried(), player.level());
                player.containerMenu.broadcastChanges();
            }
        });
    }
}
