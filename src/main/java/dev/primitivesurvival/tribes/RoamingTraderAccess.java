package dev.primitivesurvival.tribes;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
public interface RoamingTraderAccess extends TradePartner {
    RoamingTraders.State roaming();
    @Override default SimpleContainer stock(){return roaming().stock();}
    @Override default boolean acquireTrader(UUID id){return roaming().acquire(id);}
    @Override default void releaseTrader(UUID id){roaming().release(id);}
    @Override default boolean tradeAllowed(Player p){return roaming().allowed(p);}
    @Override default String culture(){return roaming().culture();}
    @Override default void caught(ServerPlayer p){roaming().offend(p);}
    @Override default void sold(ServerPlayer p){}
}
