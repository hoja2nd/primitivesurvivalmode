package dev.primitivesurvival.fire;

import com.mojang.serialization.Codec;
import java.nio.file.Files;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.*;
import net.minecraft.world.level.storage.LevelResource;

/** A persisted play clock: no wall-time catch-up, day-time commands or offline fuel drain. */
public final class LightingClock {
    public static final class State extends SavedData {
        private volatile long millis;
        public State(long millis){this.millis=millis;}
        public long millis(){return millis;}
        private void advance(){millis+=50;setDirty();}
    }
    private static volatile State clock=new State(System.currentTimeMillis());
    private static volatile MinecraftServer running;
    private static volatile long clientMillis=clock.millis;
    public static final Codec<State> CODEC=Codec.LONG.xmap(State::new,State::millis);
    public static final SavedDataType<State> TYPE=new SavedDataType<>(Identifier.parse("primitive_survival:lighting_clock"),()->{var s=new State(clock.millis);s.setDirty();return s;},CODEC,null);
    public static long now(){return running==null?clientMillis:clock.millis;}
    public static void clientSync(long millis){clientMillis=millis;}
    public static void clientTick(){if(running==null)clientMillis+=50;}
    /** Old deadlines were UTC. Anchor their first conversion at the last saved session, not today's date. */
    public static long legacyAnchor(MinecraftServer server){
        var file=server.getWorldPath(LevelResource.LEVEL_DATA_FILE);
        if(Files.isRegularFile(file))try{var root=NbtIo.readCompressed(file,NbtAccounter.unlimitedHeap());long last=root.getCompoundOrEmpty("Data").getLongOr("LastPlayed",0);if(last>0)return last;}catch(java.io.IOException e){dev.primitivesurvival.PrimitiveSurvival.LOGGER.warn("Could not read legacy lighting anchor",e);}
        return System.currentTimeMillis();
    }
    public record Sync(long millis) implements CustomPacketPayload {
        public static final Type<Sync> TYPE=new Type<>(Identifier.parse("primitive_survival:lighting_clock"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,p)->b.writeLong(p.millis),b->new Sync(b.readLong()));
        @Override public Type<Sync> type(){return TYPE;}
    }
    public static void initialize(){
        PayloadTypeRegistry.clientboundPlay().register(Sync.TYPE,Sync.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(s->{clock=new State(legacyAnchor(s));running=s;});
        ServerLevelEvents.LOAD.register((s,w)->{if(w.dimension()==Level.OVERWORLD)clock=w.getDataStorage().computeIfAbsent(TYPE);});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,s)->ServerPlayNetworking.send(handler.player,new Sync(now())));
        ServerTickEvents.START_SERVER_TICK.register(s->{if(s==running&&s.getPlayerCount()>0&&s.tickRateManager().runsNormally())clock.advance();});
        ServerTickEvents.END_SERVER_TICK.register(s->{if(s==running&&s.getTickCount()%20==0)for(var p:s.getPlayerList().getPlayers())ServerPlayNetworking.send(p,new Sync(now()));});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{if(running==s){clientMillis=clock.millis;running=null;}});
    }
}
