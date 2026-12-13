package dev.primitivesurvival.mounts;

import com.google.gson.*;
import java.util.*;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Local contact checks only for a ridden mob moving at a gallop; no world-wide entity scans. */
public final class MountImpacts {
    public record Rules(double speed,double scale,float maximum,int cooldown){}
    private static volatile Rules rules=new Rules(.35,10,8,20);
    private static final Map<Mob,Map<UUID,Long>> HITS=new WeakHashMap<>();
    public static Rules rules(){return rules;}
    public static void initialize(){
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->HITS.clear());
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:mount_impacts"),new SimpleReloadListener<Rules>(){
            @Override protected Rules prepare(PreparableReloadListener.SharedState state){
                try(var reader=state.resourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:mounts/default.json")).openAsReader()){
                    var j=JsonParser.parseReader(reader).getAsJsonObject();
                    var v=new Rules(j.has("impact_speed")?j.get("impact_speed").getAsDouble():.35,j.has("impact_scale")?j.get("impact_scale").getAsDouble():10,j.has("impact_max_damage")?j.get("impact_max_damage").getAsFloat():8,j.has("impact_cooldown_ticks")?j.get("impact_cooldown_ticks").getAsInt():20);
                    if(!Double.isFinite(v.speed)||v.speed<.1||v.speed>2||!Double.isFinite(v.scale)||v.scale<=0||v.scale>100||!Float.isFinite(v.maximum)||v.maximum<1||v.maximum>40||v.cooldown<10||v.cooldown>200)throw new IllegalArgumentException("Invalid mount impact values");return v;
                }catch(Exception e){throw new IllegalArgumentException("Invalid mount impact data",e);}
            }
            @Override protected void apply(Rules loaded,PreparableReloadListener.SharedState state){rules=loaded;}
        });
    }
    public static void moved(Mob mount,Vec3 movement){
        if(!(mount.level() instanceof ServerLevel world)||!mount.isAlive()||!(mount.getFirstPassenger() instanceof LivingEntity rider))return;
        boolean taming=mount instanceof net.minecraft.world.entity.animal.equine.AbstractHorse h&&Mounts.supports(h)&&Mounts.state(h).galloping();
        boolean dash=mount instanceof net.minecraft.world.entity.animal.camel.Camel camel&&camel.isDashing();
        if(!rider.isSprinting()&&!taming&&!dash)return;
        double speed=movement.horizontalDistance();var v=rules;
        if(speed<v.speed||speed>4)return;
        long now=world.getGameTime();var recent=HITS.computeIfAbsent(mount,k->new HashMap<>());recent.values().removeIf(until->until<=now);
        var box=mount.getBoundingBox().expandTowards(-movement.x,0,-movement.z).inflate(.08,0,.08);
        for(var victim:world.getEntitiesOfClass(Mob.class,box,e->e!=mount&&e.isAlive()&&!e.isPassengerOfSameVehicle(mount))){
            boolean animal=victim instanceof net.minecraft.world.entity.animal.Animal||dev.primitivesurvival.carcass.Carcasses.seafood(victim)||victim instanceof net.minecraft.world.entity.animal.fish.AbstractFish||victim instanceof net.minecraft.world.entity.ambient.Bat;
            if(animal&&(double)victim.getBbWidth()*victim.getBbWidth()*victim.getBbHeight()>(double)mount.getBbWidth()*mount.getBbWidth()*mount.getBbHeight()+1e-6)continue;
            var toward=victim.position().subtract(mount.position().subtract(movement));
            if(toward.x*movement.x+toward.z*movement.z<=0||recent.containsKey(victim.getUUID()))continue;
            var end=mount.getBoundingBox().getCenter();var start=end.subtract(movement);
            var contact=victim.getBoundingBox().inflate(mount.getBbWidth()/2+.08,mount.getBbHeight()/2,mount.getBbWidth()/2+.08);
            if(!contact.contains(start)&&contact.clip(start,end).isEmpty())continue;
            float damage=(float)Math.min(v.maximum,Math.max(2,(speed-v.speed)*v.scale+2));
            var source=rider instanceof Player player?mount.damageSources().playerAttack(player):mount.damageSources().mobAttack(rider);
            if(victim.hurtServer(world,source,damage))recent.put(victim.getUUID(),now+v.cooldown);
        }
    }
}
