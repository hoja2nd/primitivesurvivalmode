package dev.primitivesurvival;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Full authoritative snapshot after the native click handler has finished applying client prediction hashes. */
public final class EmberCopies {
    private static final Map<AbstractContainerMenu,ServerPlayer> PENDING=new IdentityHashMap<>();
    public static void changed(AbstractContainerMenu menu,ServerPlayer player){PENDING.put(menu,player);}
    public static void initialize(){
        ServerTickEvents.END_SERVER_TICK.register(server->{
            var ready=new IdentityHashMap<>(PENDING);PENDING.clear();
            ready.forEach((menu,player)->{if(player.containerMenu==menu)menu.sendAllDataToRemote();});
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->PENDING.clear());
    }
    private EmberCopies(){}
}
