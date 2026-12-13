package dev.primitivesurvival.tribes;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Persist collective hostility for actual property destruction, theft or livestock trespass. */
public final class CampProperty {
    private record Warning(UUID camp,UUID player,long visit){}
    private static long visit;
    private static boolean storage(net.minecraft.world.level.block.state.BlockState s){return s.is(Blocks.BARREL)||s.is(Blocks.DECORATED_POT)||s.is(Blocks.CHEST)||s.is(Blocks.TRAPPED_CHEST);}
    private static final class View {final UUID camp;final AbstractContainerMenu menu;final Container container;List<ItemStack> before=List.of();View(UUID c,AbstractContainerMenu m,Container contents){camp=c;menu=m;container=contents;}}
    private static final Map<UUID,View> VIEWS=new HashMap<>();
    private static final Map<Warning,UUID> WARNINGS=new LinkedHashMap<>();
    public static void initialize(){
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{VIEWS.clear();WARNINGS.clear();});
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{var id=handler.player.getUUID();VIEWS.remove(id);WARNINGS.keySet().removeIf(v->v.player.equals(id));});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register((entity,world)->{if(entity instanceof TribeNpc)WARNINGS.values().removeIf(id->id.equals(entity.getUUID()));});
        PlayerBlockBreakEvents.AFTER.register((level,player,pos,state,be)->{if(level instanceof ServerLevel w&&player instanceof ServerPlayer p){var owner=be instanceof CampStandard.Marker marker?marker.id:CampLedger.get(w).fixtureOwner(w,pos,state);if(owner!=null)anger(p,owner);}});
    }
    private static final Map<String,Set<net.minecraft.world.level.block.Block>> LEGACY_BLOCKS=new HashMap<>();
    /** Old saves lack fixture coordinates: recognize blueprint materials only in recorded structures. */
    static boolean legacyFixture(CampLedger.Camp camp,BlockPos at,net.minecraft.world.level.block.state.BlockState state){
        if(camp.sites().places().containsKey("fixtures")||state.isAir())return false;
        var blocks=LEGACY_BLOCKS.computeIfAbsent(camp.culture(),culture->{
            var result=new HashSet<net.minecraft.world.level.block.Block>();
            new CampPlan(BlockPos.ZERO,culture,42,false).blocks().values().stream().filter(s->!s.isAir()).forEach(s->result.add(s.getBlock()));
            result.addAll(Arrays.asList(dev.primitivesurvival.metallurgy.Facilities.BLOCKS));
            result.removeAll(Set.of(Blocks.DIRT,Blocks.GRASS_BLOCK,Blocks.DIRT_PATH,Blocks.SAND,Blocks.GRAVEL));return Set.copyOf(result);
        });
        if(!blocks.contains(state.getBlock()))return false;
        if(state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock){
            var fire=camp.sites().first("fire",camp.home());var out=net.minecraft.core.Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());var right=out.getCounterClockWise();
            int dx=at.getX()-camp.home().getX(),dz=at.getZ()-camp.home().getZ(),x=dx*right.getStepX()+dz*right.getStepZ(),z=dx*out.getStepX()+dz*out.getStepZ()+4,r=camp.sites().radius();
            if((Math.abs(x)==r&&Math.abs(z)<=r||Math.abs(z)==r&&Math.abs(x)<=r)&&Math.abs(at.getY()-camp.home().getY())<=16)return true;
        }
        for(var entry:camp.sites().places().entrySet()){
            int radius=entry.getKey().equals("pen")?9:entry.getKey().equals("fire")?3:4;
            if(!Set.of("home","warehouse","workshop","barn","pen","fire","market","bed","door","light").contains(entry.getKey()))continue;
            for(var centre:entry.getValue())if(Math.abs(at.getX()-centre.getX())<=radius&&Math.abs(at.getZ()-centre.getZ())<=radius&&at.getY()>=centre.getY()-1&&at.getY()<=centre.getY()+8)return true;
        }return false;
    }
    public static void opened(AbstractContainerMenu menu,Inventory inventory,Container container){
        if(!(inventory.player instanceof ServerPlayer p)||!(container instanceof BlockEntity be)||!(be.getLevel() instanceof ServerLevel w))return;
        var state=be.getBlockState();if(!storage(state))return;var ledger=CampLedger.get(w);var owner=ledger.propertyOwner(w,be.getBlockPos());if(owner==null)return;
        VIEWS.put(p.getUUID(),new View(owner,menu,container));
        if(ledger.hostile(owner,p.getUUID())){anger(p,owner);return;}
        var nearest=CampLife.residents(w,owner).stream().filter(n->!n.barbarian()&&n.isAlive()&&n.validTarget(p)).min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        if(nearest!=null){ledger.warning(owner,p.getUUID(),1);WARNINGS.put(new Warning(owner,p.getUUID(),++visit),nearest.getUUID());}
    }
    public static void beforeClick(AbstractContainerMenu menu,Player player){if(!(player instanceof ServerPlayer))return;var view=VIEWS.get(player.getUUID());if(view!=null&&view.menu==menu)view.before=java.util.stream.IntStream.range(0,view.container.getContainerSize()).mapToObj(i->view.container.getItem(i).copy()).toList();}
    public static void afterClick(AbstractContainerMenu menu,Player player){
        if(!(player instanceof ServerPlayer p))return;var view=VIEWS.get(p.getUUID());if(view==null||view.menu!=menu||view.before.isEmpty())return;
        for(var item:view.before){if(item.isEmpty())continue;int before=0,after=0;for(var prior:view.before)if(ItemStack.isSameItemSameComponents(item,prior))before+=prior.getCount();for(int i=0;i<view.container.getContainerSize();i++){var now=view.container.getItem(i);if(ItemStack.isSameItemSameComponents(item,now))after+=now.getCount();}if(after<before){view.before=List.of();anger(p,view.camp);return;}}
        view.before=List.of();
    }
    public static void anger(ServerPlayer player,UUID camp){
        var w=player.level();CampLedger.get(w).anger(camp,player.getUUID());WARNINGS.keySet().removeIf(v->v.camp.equals(camp)&&v.player.equals(player.getUUID()));
        for(var npc:CampLife.residents(w,camp))if(npc.validTarget(player)){npc.huntVictim=null;npc.destination=null;npc.behavior="defend";if(npc.getTarget()!=player)npc.setTarget(player);}
    }
    private static Warning warning(TribeNpc npc){if(WARNINGS.isEmpty())return null;return WARNINGS.entrySet().stream().filter(e->e.getValue().equals(npc.getUUID())).map(Map.Entry::getKey).findFirst().orElse(null);}
    public static ServerPlayer warningTarget(TribeNpc npc){if(npc.hired())return null;
        var warning=warning(npc);if(warning==null||!(npc.level() instanceof ServerLevel w))return null;var p=w.getServer().getPlayerList().getPlayer(warning.player);
        if(p==null||!p.isAlive()||p.isSpectator()||p.hasInfiniteMaterials()||p.level()!=w||npc.distanceToSqr(p)>64*64||CampLedger.get(w).hostile(warning.camp,warning.player)){WARNINGS.remove(warning);return null;}return p;
    }
    public static Goal warningGoal(TribeNpc npc){return new Goal(){long nextPath,nextHit;{setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return npc.getTarget()==null&&warningTarget(npc)!=null;}
        @Override public boolean canContinueToUse(){return canUse();}
        @Override public void tick(){var p=warningTarget(npc);if(p==null)return;var w=(ServerLevel)npc.level();npc.getLookControl().setLookAt(p,30,30);long now=w.getGameTime();
            if(npc.distanceToSqr(p)<4&&npc.getSensing().hasLineOfSight(p)){npc.getNavigation().stop();if(now>=nextHit){nextHit=now+10;if(p.hurtServer(w,npc.damageSources().mobAttack(npc),1)){npc.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT);var warning=warning(npc);if(warning!=null){WARNINGS.remove(warning);CampLedger.get(w).warning(warning.camp,p.getUUID(),2);}}}}
            else if(now>=nextPath){nextPath=now+10;npc.getNavigation().moveTo(p,1.4);}
        }
        @Override public void stop(){npc.getNavigation().stop();}
    };}
}
