package dev.primitivesurvival.entities;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;

/** A persisted wall-clock deadline; the native effect supplies HUD, inventory and milk behavior. */
public final class ScentMasking {
    public static final long DURATION_MILLIS=600_000;
    public static final AttachmentType<Long> DEADLINE=AttachmentRegistry.create(Identifier.parse("primitive_survival:scent_masking_deadline"),b->b.persistent(Codec.LONG));
    public static final Holder<MobEffect> EFFECT=Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,Identifier.parse("primitive_survival:scent_masking"),new MaskingEffect());
    private static final class MaskingEffect extends MobEffect {MaskingEffect(){super(MobEffectCategory.BENEFICIAL,0x696254);}}
    public static long remaining(Player player,long now){return Math.clamp(player.getAttachedOrElse(DEADLINE,0L)-now,0,DURATION_MILLIS);}
    public static boolean active(Player player){return player.hasEffect(EFFECT)&&remaining(player,System.currentTimeMillis())>0;}
    private static MobEffectInstance instance(long millis){return new MobEffectInstance(EFFECT,(int)((millis+49)/50),0,false,false,true);}
    public static void apply(Player player){
        player.setAttached(DEADLINE,System.currentTimeMillis()+DURATION_MILLIS);
        player.forceAddEffect(instance(DURATION_MILLIS),player);
    }
    /** Players use their timed paste; travelling traders are permanently masked. */
    public static double multiplier(LivingEntity target,boolean fleeing){return masked(target)&&(!fleeing||target.isShiftKeyDown())?.5:1;}
    public static double nativeMultiplier(LivingEntity observer,LivingEntity target){
        if(!masked(target)||!(observer instanceof Mob mob))return 1;
        if(!(mob instanceof Animal||mob instanceof net.minecraft.world.entity.animal.AgeableWaterCreature||mob instanceof net.minecraft.world.entity.animal.fish.WaterAnimal||mob instanceof net.minecraft.world.entity.ambient.AmbientCreature))return 1;
        return !fleeing(mob)||target.isShiftKeyDown()?.5:1;
    }
    public static boolean fleeing(Mob animal){
        var profile=AnimalAIConfig.get(AnimalBrain.id(animal));
        if(profile!=null)return profile.has("prey");
        // Native shy animals retain their own AI, including species without ecology profiles.
        if(animal instanceof net.minecraft.world.entity.animal.fox.Fox)return true;
        return ((AnimalBrainAccess)animal).primitive$goals().getAvailableGoals().stream().anyMatch(w->
            w.getGoal() instanceof dev.primitivesurvival.mixin.ScentAvoidGoalAccessor avoid&&avoid.primitive$avoidClass().isAssignableFrom(Player.class));
    }
    public static void tick(Player player,long now){
        if(!player.hasAttached(DEADLINE))return;
        long left=remaining(player,now);
        if(left==0||!player.isAlive()||!player.hasEffect(EFFECT)){
            player.removeAttached(DEADLINE);player.removeEffect(EFFECT);return;
        }
        // Resynchronize after lag, pauses, fast ticks or reconnect without extending the deadline.
        if(Math.abs(player.getEffect(EFFECT).getDuration()-(left+49)/50)>20)player.forceAddEffect(instance(left),player);
    }
    public static void initialize(){ServerTickEvents.START_SERVER_TICK.register(server->{long now=System.currentTimeMillis();for(var player:server.getPlayerList().getPlayers())tick(player,now);});}
    private static boolean masked(LivingEntity target){return target instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader||target instanceof Player player&&active(player);}
}
