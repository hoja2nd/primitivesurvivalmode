package dev.primitivesurvival.client.appearance;

import dev.primitivesurvival.appearance.*;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerSkin;

public final class AppearanceClient {
    private static final Map<UUID,AppearanceProfile> PLAYERS=new HashMap<>();
    private static AppearanceProfile queued;
    public static AppearanceProfile profile(UUID player){return PLAYERS.get(player);}
    public static PlayerSkin skin(UUID player,PlayerSkin original){
        var mc=Minecraft.getInstance();
        var profile=mc.player!=null&&mc.player.getUUID().equals(player)&&mc.gui.screen() instanceof AppearanceScreen screen?screen.draft():PLAYERS.get(player);
        return profile==null?original:AppearanceTextures.skin(profile,original);
    }
    public static void initialize(){
        ClientPlayNetworking.registerGlobalReceiver(AppearancePayloads.Open.TYPE,(payload,context)->{if(!AppearanceCatalog.valid(payload.profile()))return;if(Boolean.getBoolean("primitive.skipAppearanceScreen"))ClientPlayNetworking.send(new AppearancePayloads.Closed());else queued=payload.profile();});
        ClientPlayNetworking.registerGlobalReceiver(AppearancePayloads.State.TYPE,(payload,context)->{if(AppearanceCatalog.valid(payload.profile()))PLAYERS.put(payload.player(),payload.profile());});
        ClientPlayNetworking.registerGlobalReceiver(AppearancePayloads.Forget.TYPE,(payload,context)->PLAYERS.remove(payload.player()));
        ClientPlayNetworking.registerGlobalReceiver(AppearancePayloads.Result.TYPE,(payload,context)->{if(context.client().gui.screen() instanceof AppearanceScreen screen)screen.result(payload.accepted());});
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->client.execute(()->{queued=null;PLAYERS.clear();AppearanceTextures.clear();}));
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(queued!=null&&client.player!=null&&client.level!=null&&client.gui.overlay()==null&&client.gui.screen()==null){var profile=queued;queued=null;client.gui.setScreen(new AppearanceScreen(profile));}
        });
    }
}
