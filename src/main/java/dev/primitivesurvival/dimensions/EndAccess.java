package dev.primitivesurvival.dimensions;

import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;

/** The native permission-checked /teleport command also goes through ServerPlayer.teleport. */
public final class EndAccess {
    private static final ThreadLocal<ServerPlayer> COMMAND_TARGET=new ThreadLocal<>();
    public static boolean commanded(ServerPlayer player){return COMMAND_TARGET.get()==player;}
    public static boolean command(ServerPlayer player,BooleanSupplier action){
        var previous=COMMAND_TARGET.get();
        COMMAND_TARGET.set(player);
        try{return action.getAsBoolean();}
        finally{if(previous==null)COMMAND_TARGET.remove();else COMMAND_TARGET.set(previous);}
    }
}
