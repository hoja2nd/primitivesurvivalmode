package dev.primitivesurvival.tribes;

import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** All recruitment, prices and target permissions are authoritative on the server. */
public final class Mercenaries {
    private static final String GIFT_TAG = "primitive_survival.mercenary_gift";
    private static final double OFFER_RANGE = 6, PICKUP_RANGE = 2.5;
    public record Price(int obsidian,int metal){public int total(){return 50+obsidian+metal;}}
    public static Price price(TribeNpc npc){
        boolean obsidian=false;double metal=0;
        for(var slot:new EquipmentSlot[]{EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
            var item=npc.getItemBySlot(slot);if(item.isEmpty())continue;
            metal+=MetalEquipmentValue.value(item);
            if(slot==EquipmentSlot.MAINHAND||slot==EquipmentSlot.OFFHAND)obsidian|=BuiltInRegistries.ITEM.getKey(item.getItem()).getPath().startsWith("obsidian_");
        }
        return new Price(obsidian?25:0,(int)Math.ceil(metal-1e-9));
    }
    public static ServerPlayer owner(TribeNpc npc){return npc.hired()&&npc.level() instanceof ServerLevel w?w.getServer().getPlayerList().getPlayer(npc.employer()):null;}
    public static boolean isGift(ItemEntity item) { return item.entityTags().contains(GIFT_TAG); }

    /** Only a world drop from the selected hotbar slot can become a gift. */
    public static void offerDrop(ServerPlayer player, ItemEntity item) {
        if (MercenaryRoster.get(player.level()).count(player.getUUID()) == 0) return;
        if (!player.level().getEntitiesOfClass(TribeNpc.class, player.getBoundingBox().inflate(OFFER_RANGE),
                npc -> player.getUUID().equals(npc.employer()) && npc.isAlive()
                    && npc.distanceToSqr(player) <= OFFER_RANGE*OFFER_RANGE).isEmpty()) item.addTag(GIFT_TAG);
    }

    private static void collectGifts(TribeNpc npc, ServerPlayer player, ServerLevel world) {
        if (npc.distanceToSqr(player) > OFFER_RANGE*OFFER_RANGE) return;
        var inventory = npc.mercenaryInventory();
        for (var item : world.getEntitiesOfClass(ItemEntity.class, npc.getBoundingBox().inflate(PICKUP_RANGE),
                drop -> drop.isAlive() && isGift(drop) && drop.getOwner() == player
                    && npc.distanceToSqr(drop) <= PICKUP_RANGE*PICKUP_RANGE)) {
            if (!npc.getSensing().hasLineOfSight(item)) continue;
            var stack = item.getItem();
            var remaining = inventory.addItem(stack.copy());
            int taken = stack.getCount() - remaining.getCount();
            if (taken <= 0) continue;
            npc.take(item, taken);
            if (remaining.isEmpty()) item.discard();
            else item.setItem(remaining);
        }
    }
    private static List<Container> purses(ServerPlayer p){return List.of(p.getInventory(),MaterialPouch.get(p));}
    private static int coins(ServerPlayer p){int count=0;for(var c:purses(p))for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(Minerals.GOLD_COIN))count+=c.getItem(i).getCount();return count;}
    /** Return localized status suffix; no mutation until ownership, range, price and funds pass. */
    public static String hire(ServerPlayer p,TribeNpc npc){
        if(npc.hired()||!npc.tradeAllowed(p)||!p.isAlive()||p.isSpectator()||!p.isWithinEntityInteractionRange(npc,4))return "unavailable";
        var roster=MercenaryRoster.get(p.level());if(roster.count(p.getUUID())>=3)return "full";
        int cost=price(npc).total();if(coins(p)<cost)return "funds";
        if(MercenaryRoster.ambiguous(npc)||!roster.claim(npc.getUUID(),p.getUUID()))return "full";
        int remaining=cost;for(var c:purses(p)){for(int i=0;i<c.getContainerSize()&&remaining>0;i++){var stack=c.getItem(i);if(stack.is(Minerals.GOLD_COIN)){int n=Math.min(remaining,stack.getCount());stack.shrink(n);remaining-=n;}}c.setChanged();}
        npc.employ(p.getUUID(),0);roster.remember(npc,p.level());npc.mercenary.rememberOwner(p);return "hired";
    }
    public static boolean dismiss(TribeNpc npc){
        if (!(npc.level() instanceof ServerLevel world) || !npc.hired()
            || !CampLedger.get(world).inDimension(npc.campId(),world)) return false;
        if(MercenaryRoster.ambiguous(npc))return false;
        MercenaryRoster.get(world).release(npc.getUUID(),npc.employer());
        npc.employ(null,0);
        npc.beginCombatReturn();
        return true;
    }
    public static Goal follow(TribeNpc npc){return new Goal(){long next;{setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return npc.hired()&&!npc.mercenary.pending&&npc.getTarget()==null;}
        @Override public boolean canContinueToUse(){return canUse();}
        @Override public void tick(){var p=owner(npc);if(p==null||!p.isAlive()||p.isSpectator()||p.level()!=npc.level()||npc.trading()){npc.getNavigation().stop();return;}npc.getLookControl().setLookAt(p,30,30);if(npc.distanceToSqr(p)<9){npc.getNavigation().stop();return;}long now=npc.level().getGameTime();if(now<next)return;next=now+10;
            npc.getNavigation().moveTo(p,1.4);
        }
        @Override public void stop(){npc.getNavigation().stop();}
    };}
    public static boolean friendly(TribeNpc n,LivingEntity other){return other.getUUID().equals(n.employer())||other instanceof TribeNpc t&&t.hired()&&Objects.equals(t.employer(),n.employer())||other instanceof OwnableEntity pet&&pet.getOwnerReference()!=null&&pet.getOwnerReference().getUUID().equals(n.employer());}
    public static final class Controller {
        private final TribeNpc npc;private UUID authorized,offensive;private int ownerHit=-1,ownerHurt=-1,selfHurt=-1;private long nextScan,nextEquipment;private UUID seenOwner;
        private boolean pending;
        private long nextClaim;
        public Controller(TribeNpc npc){this.npc=npc;}
        public void reset(){pending=false;nextClaim=0;authorized=offensive=seenOwner=null;ownerHit=ownerHurt=selfHurt=-1;nextScan=nextEquipment=0;}
        public void rememberOwner(ServerPlayer p){seenOwner=p.getUUID();ownerHit=p.getLastHurtMobTimestamp();ownerHurt=p.getLastHurtByMobTimestamp();selfHurt=npc.getLastHurtByMobTimestamp();}
        public boolean permits(LivingEntity target){return !pending&&target!=null&&!friendly(npc,target)&&(target.getUUID().equals(offensive)||npc.commandMode()==1&&target.getUUID().equals(authorized));}
        public void threatened(LivingEntity attacker){if(!pending&&npc.commandMode()==1&&!friendly(npc,attacker)){authorized=attacker.getUUID();npc.setTarget(attacker);}}
        public void update(ServerLevel w){
            if(pending&&w.getGameTime()<nextClaim)return;
            var roster=MercenaryRoster.get(w);
            // A failed reconciliation is not a player's request to terminate the contract.
            if(MercenaryRoster.ambiguous(npc)||!roster.claim(npc.getUUID(),npc.employer())){
                pending=true;
                nextClaim=w.getGameTime()+20;
                npc.setTarget(null);
                npc.getNavigation().stop();
                npc.behavior="waiting";
                return;
            }
            pending=false;
            npc.destination=null;npc.huntVictim=npc.raidTarget=null;npc.returningFromCombat=npc.retreating=false;npc.behavior="follow";
            roster.remember(npc,w);
            var p=owner(npc);if(p==null||!p.isAlive()||p.isSpectator()||p.level()!=w){npc.setTarget(null);return;}
            long now = w.getGameTime();
            if(!p.getUUID().equals(seenOwner))rememberOwner(p);
            if(ownerHit!=p.getLastHurtMobTimestamp()){ownerHit=p.getLastHurtMobTimestamp();var victim=p.getLastHurtMob();if(victim!=null&&npc.validTarget(victim)){offensive=victim.getUUID();npc.setTarget(victim);}}
            if(npc.commandMode()==1){
                if(ownerHurt!=p.getLastHurtByMobTimestamp()){ownerHurt=p.getLastHurtByMobTimestamp();var a=p.getLastHurtByMob();if(a!=null&&npc.validTarget(a))threatened(a);}
                if(selfHurt!=npc.getLastHurtByMobTimestamp()){selfHurt=npc.getLastHurtByMobTimestamp();var a=npc.getLastHurtByMob();if(a!=null&&npc.validTarget(a))threatened(a);}
                if(npc.getTarget()==null&&w.getGameTime()>=nextScan){nextScan=w.getGameTime()+10;var a=w.getEntitiesOfClass(Mob.class,npc.getBoundingBox().inflate(32),m->npc.validTarget(m)&&(m.getTarget()==npc||m.getTarget()==p)).stream().min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);if(a!=null)threatened(a);}
            }
            if(npc.getTarget()!=null&&(!permits(npc.getTarget())||!npc.canPursue(npc.getTarget())||npc.distanceToSqr(p)>64*64)){npc.setTarget(null);npc.getNavigation().stop();}
            if (now >= nextEquipment) {
                nextEquipment = now + 10;
                collectGifts(npc,p,w);
                MercenaryEquipment.update(npc);
            }
        }
    }
}
