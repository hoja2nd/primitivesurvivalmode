package dev.primitivesurvival.client;

import dev.primitivesurvival.combat.JavelinItem;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.network.JavelinShot;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

/** Cosmetic state only. An accepted server throw starts one throwing stroke. */
public final class AtlatlMotion {
    public static final int THROW_TICKS=12;
    public record Pose(boolean enabled,float windup,float stroke,float releaseAge){
        public static final Pose NONE=new Pose(false,0,0,-1);
        public boolean throwing(){return enabled&&releaseAge>=0&&releaseAge<THROW_TICKS;}
        public float elbowRadians(){return (90+35*windup-80*stroke)*(float)Math.PI/180;}
    }
    private static final class Track {
        Item item;boolean using;int slot=-1;float lastWindup;
        float releaseAt=-100,releaseWindup,cancelAt=-100,cancelWindup,latest=-100;
    }
    private static final Map<Player,EnumMap<InteractionHand,Track>> TRACKS=new WeakHashMap<>();
    private static Object level;
    public static boolean launcher(ItemStack stack){return stack.getItem() instanceof JavelinItem;}
    private static float smooth(float value){float t=Mth.clamp(value,0,1);return t*t*(3-2*t);}
    private static Track track(Player player, InteractionHand hand) {
        return TRACKS.computeIfAbsent(player,p->new EnumMap<>(InteractionHand.class)).computeIfAbsent(hand,h->new Track());
    }
    private static int slot(Player player, InteractionHand hand) {
        return hand==InteractionHand.MAIN_HAND?player.getInventory().getSelectedSlot():-1;
    }
    private static void confirm(Player player, InteractionHand hand, int chargeTicks) {
        var stack=player.getItemInHand(hand);
        if(!launcher(stack))return;
        var track=track(player,hand);
        track.item=stack.getItem();track.slot=slot(player,hand);
        track.releaseAt=Math.max(player.tickCount,track.latest);
        track.releaseWindup=smooth(chargeTicks/(float)JavelinItem.FULL_CHARGE_TICKS);
        track.cancelAt=-100;
    }
    public static Pose pose(Player player,HumanoidArm arm,float partialTicks){
        var hand=arm==player.getMainArm()?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
        var stack=player.getItemInHand(hand);
        var track=track(player,hand);
        int slot=slot(player,hand);
        if(!launcher(stack)){track.item=null;track.releaseAt=-100;track.using=false;return Pose.NONE;}
        if(hand==InteractionHand.OFF_HAND&&ArmShield.equipped(player)&&player.isUsingItem()&&player.getUsedItemHand()==hand)return Pose.NONE;
        float now=Math.max(player.tickCount+partialTicks,track.latest);track.latest=now;
        boolean loaded=stack.has(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES);
        boolean using=loaded&&player.isUsingItem()&&player.getUsedItemHand()==hand;
        boolean same=track.item==stack.getItem()&&track.slot==slot;
        if(!same){track.releaseAt=-100;track.cancelAt=-100;track.lastWindup=0;track.using=false;}
        if(same&&track.using&&!using&&loaded){track.cancelAt=now;track.cancelWindup=track.lastWindup;}
        float windup=0,stroke=0,age=now-track.releaseAt;
        if(age>=0&&age<THROW_TICKS){
            float forward=smooth(age/4F);windup=track.releaseWindup*(1-forward);
            stroke=forward*(1-smooth((age-5)/7F));
        }else if(using){
            windup=smooth((player.getTicksUsingItem()+partialTicks)/20F);
            track.lastWindup=windup;track.cancelAt=-100;
        }else if(now-track.cancelAt<6){windup=track.cancelWindup*(1-smooth((now-track.cancelAt)/6));}
        track.item=stack.getItem();track.slot=slot;track.using=using;
        return new Pose(true,windup,stroke,age<THROW_TICKS?age:-1);
    }
    public static void initialize(){
        ClientPlayNetworking.registerGlobalReceiver(JavelinShot.TYPE,(shot,context)->{
            var current=context.client().level;
            if(current==null)return;
            if(level!=current){TRACKS.clear();level=current;}
            var shooter=context.player().getId()==shot.playerId()?context.player():current.getEntity(shot.playerId());
            if(shooter instanceof Player player)confirm(player,shot.hand(),shot.chargeTicks());
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(level!=client.level){TRACKS.clear();level=client.level;}
            if(client.level!=null)for(var player:client.level.players())for(var arm:HumanoidArm.values())pose(player,arm,0);
        });
    }
}
