package dev.primitivesurvival.tribes;

import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.brewing.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;

/** Swap an owned bottle with the held weapon in its original stock slot, then use it natively. */
final class PaleCombatDrinking {
    private final TribeNpc npc;
    private boolean active;
    private int bag,slot;
    private long next;
    PaleCombatDrinking(TribeNpc npc){this.npc=npc;}
    boolean active(){return active;}
    private SimpleContainer inventory(){return bag==1?npc.cargo:npc.stock();}
    static boolean hasNetherHerb(ItemStack bottle){
        var dose=bottle.get(ModComponents.HERBAL_DOSE);
        return dose!=null && dose.herbs().contains("nether_wart");
    }
    void beforeTick(){
        if(!active||!npc.pale()||!(npc.level() instanceof ServerLevel)||!npc.isAlive())return;
        if(hasNetherHerb(npc.getMainHandItem())){
            // A legacy save may have stopped mid-drink. Let afterTick restore the untouched bottle.
            if(npc.isUsingItem())npc.stopUsingItem();
            return;
        }
        if(!npc.isUsingItem()&&npc.getMainHandItem().getItem() instanceof HerbalDrinkItem)npc.startUsingItem(InteractionHand.MAIN_HAND);
    }
    void afterTick(){
        if(!npc.pale()||!(npc.level() instanceof ServerLevel w)||!npc.isAlive())return;
        if(active){
            if(npc.isUsingItem()){if(!npc.escapingFire)npc.getNavigation().stop();return;}
            var inventory=inventory();var remains=npc.getMainHandItem();npc.setItemSlot(EquipmentSlot.MAINHAND,inventory.getItem(slot));inventory.setItem(slot,remains);active=false;next=w.getGameTime()+200;return;
        }
        long now=w.getGameTime();if(npc.escapingFire||now<next||npc.isNoAi()||npc.trading()||npc.isUsingItem()||!npc.validTarget(npc.getTarget()))return;next=now+20;
        var bags=new SimpleContainer[]{npc.stock(),npc.cargo};
        for(int b=0;b<bags.length;b++)for(int i=0;i<bags[b].getContainerSize();i++){
            var bottle=bags[b].getItem(i);if(!(bottle.getItem() instanceof HerbalDrinkItem)||hasNetherHerb(bottle)||!useful(bottle))continue;
            bag=b;slot=i;bags[b].setItem(i,npc.getMainHandItem());npc.setItemSlot(EquipmentSlot.MAINHAND,bottle);active=true;npc.getNavigation().stop();npc.startUsingItem(InteractionHand.MAIN_HAND);return;
        }
    }
    private boolean useful(ItemStack bottle){var dose=bottle.get(ModComponents.HERBAL_DOSE);if(dose==null)return false;return dose.effects().stream().anyMatch(e->{if(!BrewingEffects.exists(e.id()))return false;var held=npc.getEffect(BrewingEffects.effect(e.id()));return held==null||held.getAmplifier()<e.amplifier()||held.getDuration()<Math.min(200,e.ticks()/4);});}
    void save(ValueOutput out){out.putBoolean("PrimitiveCombatDrink",active);out.putInt("PrimitiveCombatDrinkBag",bag);out.putInt("PrimitiveCombatDrinkSlot",slot);out.putLong("PrimitiveCombatDrinkNext",next);}
    void load(ValueInput in){bag=in.getIntOr("PrimitiveCombatDrinkBag",0);slot=in.getIntOr("PrimitiveCombatDrinkSlot",0);active=in.getBooleanOr("PrimitiveCombatDrink",false)&&(bag==0||bag==1)&&slot>=0&&slot<(bag==1?8:18);next=in.getLongOr("PrimitiveCombatDrinkNext",0);}
}
