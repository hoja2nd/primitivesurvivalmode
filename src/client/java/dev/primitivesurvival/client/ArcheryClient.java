package dev.primitivesurvival.client;
import dev.primitivesurvival.combat.Archery;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.item.BowItem;

/** Apply only the difference of a smooth aim offset; mouse input is never overwritten. */
public final class ArcheryClient {
    private static float lastYaw,lastPitch;private static net.minecraft.client.player.LocalPlayer player;
    public static void initialize(){ClientTickEvents.END_CLIENT_TICK.register(c->{
        if(c.player==null){lastYaw=lastPitch=0;player=null;return;}
        if(c.player!=player){lastYaw=lastPitch=0;player=c.player;}
        float yaw=0,pitch=0;if(c.player.isUsingItem()&&c.player.getUseItem().getItem() instanceof BowItem){var bow=c.player.getUseItem();int t=c.player.getTicksUsingItem();yaw=(float)Archery.yaw(bow,t);pitch=(float)Archery.pitch(bow,t);}
        c.player.setYRot(c.player.getYRot()+yaw-lastYaw);float basePitch=net.minecraft.util.Mth.clamp(c.player.getXRot()-lastPitch,-90,90),nextPitch=net.minecraft.util.Mth.clamp(basePitch+pitch,-90,90);c.player.setXRot(nextPitch);lastYaw=yaw;lastPitch=nextPitch-basePitch;
    });}
}
