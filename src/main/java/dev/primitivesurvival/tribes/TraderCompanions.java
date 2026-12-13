package dev.primitivesurvival.tribes;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.ai.village.poi.*;
import net.minecraft.world.phys.Vec3;
/** Deferred until the trader really enters the level; adopt native companions before filling missing ones. */
public final class TraderCompanions {
    private static final Map<ServerLevel,Map<UUID,Long>> PENDING=new IdentityHashMap<>();
    public static void initialize(){ServerTickEvents.END_LEVEL_TICK.register(TraderCompanions::tick);ServerLifecycleEvents.SERVER_STOPPED.register(s->PENDING.clear());net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((animal,source,base,damage,blocked)->{if(damage>0)attacked(animal,source);});net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register(TraderCompanions::attacked);}
    public static void resume(WanderingTrader n){if(n.level() instanceof ServerLevel w&&((RoamingTraderAccess)n).roaming().companionsPending())PENDING.computeIfAbsent(w,k->new HashMap<>()).put(n.getUUID(),w.getGameTime());}
    public static void releaseForCombat(WanderingTrader n){
        if(!(n.level() instanceof ServerLevel w))return;
        var pending=PENDING.get(w);if(pending!=null)pending.remove(n.getUUID());
        ((RoamingTraderAccess)n).roaming().companionsComplete();
        for(var llama:w.getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(24),l->l.getLeashHolder()==n))llama.dropLeash();
        if(n.isLeashed())n.dropLeash();
    }
    private static void tick(ServerLevel w){var pending=PENDING.get(w);if(pending==null)return;for(var id:List.copyOf(pending.keySet())){if(w.getGameTime()<pending.get(id))continue;var e=w.getEntity(id);if(!(e instanceof WanderingTrader n)||!n.isAlive()){pending.remove(id);continue;}var state=((RoamingTraderAccess)n).roaming();
        if(state.spawnProfilePending()){var p=w.getNearestPlayer(n,48);var reference=p==null?n.blockPosition():p.blockPosition();reference=w.getPoiManager().find(t->t.is(PoiTypes.MEETING),at->true,reference,48,PoiManager.Occupancy.ANY).orElse(reference);if(n.getDespawnDelay()==0)n.setDespawnDelay(48000);n.setWanderTarget(reference);n.setHomeTo(reference,16);state.spawnProfileApplied();}
        int count=w.getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(16),l->l.isAlive()&&l.getLeashHolder()==n).size();
        for(int r=2;r<=4&&count<2;r++)for(int dx=-r;dx<=r&&count<2;dx++)for(int dz=-r;dz<=r&&count<2;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;int x=n.blockPosition().getX()+dx,z=n.blockPosition().getZ()+dz;if(w.getChunkSource().getChunkNow(x>>4,z>>4)==null)continue;
            var at=new BlockPos(x,w.getHeight(SpawnPlacements.getHeightmapType(EntityTypes.WANDERING_TRADER),x,z),z);if(Math.abs(at.getY()-n.getY())>3||!SpawnPlacements.getPlacementType(EntityTypes.WANDERING_TRADER).isSpawnPositionOk(w,at,EntityTypes.WANDERING_TRADER)||!w.noCollision(EntityTypes.TRADER_LLAMA.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(at))))continue;
            var llama=EntityTypes.TRADER_LLAMA.spawn(w,at,EntitySpawnReason.EVENT);if(llama!=null){llama.setLeashedTo(n,true);count++;}
        }
        if(count>=2){state.companionsComplete();pending.remove(id);}else pending.put(id,w.getGameTime()+20);
    }if(pending.isEmpty())PENDING.remove(w);}
    /** Native leash ownership identifies the one trader to defend a companion, including fatal hits. */
    private static void attacked(LivingEntity animal,net.minecraft.world.damagesource.DamageSource source){
        if(!(animal instanceof TraderLlama llama)||!(animal.level() instanceof ServerLevel)||!(llama.getLeashHolder() instanceof WanderingTrader owner)||!owner.isAlive()||owner.isRemoved())return;
        if(!(source.getEntity() instanceof LivingEntity attacker)||attacker==owner||!attacker.isAlive()||attacker.isRemoved()||attacker instanceof net.minecraft.world.entity.player.Player p&&(p.isSpectator()||p.hasInfiniteMaterials()))return;
        ((RoamingTraderAccess)owner).roaming().offend(attacker);
    }
}
