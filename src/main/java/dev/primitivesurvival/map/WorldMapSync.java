package dev.primitivesurvival.map;

import dev.primitivesurvival.world.earth.EarthWorld;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** Server supplies only a persistent save identity and preset, never generates chunks for the map. */
public final class WorldMapSync {
    private static final Map<MinecraftServer,String> IDS=new IdentityHashMap<>();
    public record Info(String world,String dimension,int width,int height) implements CustomPacketPayload {
        public static final Type<Info> TYPE=new Type<>(Identifier.parse("primitive_survival:map_info"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Info> CODEC=StreamCodec.of(
            (b,p)->{b.writeUtf(p.world,64);b.writeUtf(p.dimension,256);b.writeVarInt(p.width);b.writeVarInt(p.height);},
            b->new Info(b.readUtf(64),b.readUtf(256),b.readVarInt(),b.readVarInt()));
        @Override public Type<Info> type(){return TYPE;}
    }
    public static void initialize(){
        PortalMarkers.initialize();
        PayloadTypeRegistry.clientboundPlay().register(Info.TYPE,Info.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(server->{
            var path=server.getWorldPath(LevelResource.ROOT).resolve("primitive-map.id");
            try {
                if(!Files.exists(path))Files.writeString(path,UUID.randomUUID().toString(),StandardOpenOption.CREATE_NEW);
                IDS.put(server,UUID.fromString(Files.readString(path).trim()).toString());
            }catch(Exception e){throw new IllegalStateException("Cannot read persistent map identity",e);}
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(IDS::remove);
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->send(handler.player));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player,from,to)->send(player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer,newPlayer,alive)->send(newPlayer));
    }
    private static void send(ServerPlayer player){
        if(!ServerPlayNetworking.canSend(player,Info.TYPE))return;
        var map=EarthWorld.projection(player.level().getChunkSource().getGenerator());
        ServerPlayNetworking.send(player,new Info(IDS.get(player.level().getServer()),player.level().dimension().identifier().toString(),
            map==null?0:map.width(),map==null?0:map.height()));
    }
    private WorldMapSync(){}
}
