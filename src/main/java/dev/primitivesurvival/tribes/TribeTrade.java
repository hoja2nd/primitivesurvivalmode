package dev.primitivesurvival.tribes;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

public final class TribeTrade {
    public record Sync(int menu,String json) implements CustomPacketPayload {
        public static final Type<Sync> TYPE=new Type<>(Identifier.parse("primitive_survival:tribe_trade"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,v)->{b.writeVarInt(v.menu);b.writeUtf(v.json,16384);},b->new Sync(b.readVarInt(),b.readUtf(16384)));
        @Override public Type<Sync> type(){return TYPE;}
    }
    public static void initialize(){PayloadTypeRegistry.clientboundPlay().register(Sync.TYPE,Sync.CODEC);}
    public static void open(ServerPlayer p,TradePartner npc){
        if(!npc.tradeAllowed(p))return;
        p.openMenu(new SimpleMenuProvider((id,inventory,owner)->new TradeMenu(id,inventory,npc),npc.entity() instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader?npc.entity().getDisplayName():Component.translatable("primitive.trade.title",Component.translatable("primitive.culture."+npc.culture()))));
        if(p.containerMenu instanceof TradeMenu menu){var j=new JsonObject();j.addProperty("culture",npc.culture());j.addProperty("negotiation",true);ServerPlayNetworking.send(p,new Sync(menu.containerId,j.toString()));}
    }
}
