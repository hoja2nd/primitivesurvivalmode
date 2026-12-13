package dev.primitivesurvival.tribes;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** Both settled and travelling merchants use the same finite, atomic escrow trade. */
public interface TradePartner {
    default Mob entity(){return (Mob)this;}
    SimpleContainer stock();
    boolean acquireTrader(UUID player);
    void releaseTrader(UUID player);
    boolean tradeAllowed(Player player);
    String culture();
    void caught(ServerPlayer player);
    void sold(ServerPlayer player);
}
