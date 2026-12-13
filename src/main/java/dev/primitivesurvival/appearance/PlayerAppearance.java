package dev.primitivesurvival.appearance;

import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerAppearance {
    public static final AttachmentType<AppearanceProfile> TYPE=AttachmentRegistry.create(Identifier.parse("primitive_survival:appearance"),b->b.persistent(AppearanceProfile.CODEC).copyOnDeath());
    private static final Map<UUID,Integer> LAST_EDIT=new HashMap<>();
    private static final Set<UUID> INITIAL_CREATION=new HashSet<>();
    public static boolean protectedCreation(ServerPlayer player){return INITIAL_CREATION.contains(player.getUUID())&&get(player)==null;}
    public static void finishCreation(ServerPlayer player){INITIAL_CREATION.remove(player.getUUID());}
    public static void beginCreation(ServerPlayer player){if(get(player)==null)INITIAL_CREATION.add(player.getUUID());}
    public static AppearanceProfile get(ServerPlayer player){return player.getAttached(TYPE);}
    public static boolean accept(ServerPlayer player,AppearanceProfile profile){
        if(!AppearanceCatalog.valid(profile))return false;
        int tick=player.level().getServer().getTickCount();
        if(tick-LAST_EDIT.getOrDefault(player.getUUID(),tick-5)<5)return false;
        LAST_EDIT.put(player.getUUID(),tick);player.setAttached(TYPE,profile);finishCreation(player);
        for(var other:player.level().getServer().getPlayerList().getPlayers())send(other,new AppearancePayloads.State(player.getUUID(),profile));
        return true;
    }
    private static void send(ServerPlayer player,net.minecraft.network.protocol.common.custom.CustomPacketPayload packet){if(ServerPlayNetworking.canSend(player,packet.type()))ServerPlayNetworking.send(player,packet);}
    public static void open(ServerPlayer player){send(player,new AppearancePayloads.Open(get(player)==null?AppearanceProfile.DEFAULT.with(0,AppearanceCatalog.firstSkin()):get(player)));}
    public static void initialize(){
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->{LAST_EDIT.clear();INITIAL_CREATION.clear();});
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity,source,amount)->!(entity instanceof ServerPlayer player&&protectedCreation(player)));
        PayloadTypeRegistry.serverboundPlay().register(AppearancePayloads.Submit.TYPE,AppearancePayloads.Submit.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AppearancePayloads.Closed.TYPE,AppearancePayloads.Closed.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AppearancePayloads.Closed.TYPE,(payload,context)->finishCreation(context.player()));
        PayloadTypeRegistry.clientboundPlay().register(AppearancePayloads.Open.TYPE,AppearancePayloads.Open.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AppearancePayloads.State.TYPE,AppearancePayloads.State.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AppearancePayloads.Result.TYPE,AppearancePayloads.Result.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AppearancePayloads.Forget.TYPE,AppearancePayloads.Forget.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AppearancePayloads.Submit.TYPE,(payload,context)->send(context.player(),new AppearancePayloads.Result(accept(context.player(),payload.profile()))));
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->{
            var player=handler.player;var profile=get(player);
            if(profile!=null&&!AppearanceCatalog.valid(profile)){profile=AppearanceProfile.DEFAULT;player.setAttached(TYPE,profile);}
            // JOIN can run before PlayerList inserts the joining player. Always sync self explicitly.
            if(profile!=null)send(player,new AppearancePayloads.State(player.getUUID(),profile));
            for(var other:server.getPlayerList().getPlayers())if(other!=player&&get(other)!=null)send(player,new AppearancePayloads.State(other.getUUID(),get(other)));
            if(profile==null){if(ServerPlayNetworking.canSend(player,AppearancePayloads.Open.TYPE))beginCreation(player);open(player);}else for(var other:server.getPlayerList().getPlayers())if(other!=player)send(other,new AppearancePayloads.State(player.getUUID(),profile));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{finishCreation(handler.player);LAST_EDIT.remove(handler.player.getUUID());for(var other:server.getPlayerList().getPlayers())if(other!=handler.player)send(other,new AppearancePayloads.Forget(handler.player.getUUID()));});
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,environment)->dispatcher.register(Commands.literal("primitive").then(Commands.literal("appearance").executes(ctx->{var player=ctx.getSource().getPlayerOrException();if(!ServerPlayNetworking.canSend(player,AppearancePayloads.Open.TYPE)){ctx.getSource().sendFailure(Component.translatable("primitive.appearance.mod_required"));return 0;}open(player);return 1;}))));
    }
}
