package dev.primitivesurvival.tribes;

import dev.primitivesurvival.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.storage.MaterialPouch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;

/** One finite provisioned torch, real hand swaps, saved fuel and no replacement of a consuming hand. */
public final class NpcNightLight {
    private final Mob npc;
    private ItemStack reserve=ItemStack.EMPTY,previous=ItemStack.EMPTY;
    private boolean ready,equipped,previousLeft;
    private long next;
    public NpcNightLight(Mob npc){this.npc=npc;}
    public boolean equipped(){return equipped;}
    private SimpleContainer[] bags(){return npc instanceof TribeNpc n?new SimpleContainer[]{n.stock(),n.cargo}:new SimpleContainer[]{((RoamingTraderAccess)npc).roaming().stock(),((net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader)npc).getInventory()};}
    private void stow(ItemStack stack){if(stack.isEmpty())return;for(var bag:bags()){MaterialPouch.insert(bag,stack);if(stack.isEmpty())return;}if(npc.level() instanceof ServerLevel w)npc.spawnAtLocation(w,stack);}
    public void suspend(){if(!equipped)return;reserve=npc.getOffhandItem();npc.setItemSlot(EquipmentSlot.OFFHAND,previous);previous=ItemStack.EMPTY;npc.setLeftHanded(previousLeft);equipped=false;}
    public void tick(){
        if(!(npc.level() instanceof ServerLevel w)||!npc.isAlive()||npc.isRemoved())return;
        if(npc.isSleeping()){suspend();return;}
        if(!ready){ready=true;if(Torches.is(npc.getOffhandItem())){equipped=true;previousLeft=npc.getMainArm()==HumanoidArm.LEFT;npc.setLeftHanded(false);}else reserve=new ItemStack(Torches.ITEM);}
        long time=w.getGameTime();if(time<next)return;next=time+10;long now=LightingClock.now();
        boolean wet=HeldFireWater.wet(w,npc.getEyePosition()),dark=w.isDarkOutside()||w.getMaxLocalRawBrightness(npc.blockPosition())<=7;
        if(equipped){
            var torch=npc.getOffhandItem();if(Torches.is(torch)){Torches.start(torch);npc.setItemSlot(EquipmentSlot.OFFHAND,wet?Torches.extinguish(torch,now):Torches.tick(torch,now));}
            if(!dark||wet||!Torches.is(npc.getOffhandItem()))suspend();
        }
        if(!equipped&&!reserve.isEmpty()&&Torches.is(reserve)&&reserve.has(ModComponents.TORCH_DEADLINE))reserve=Torches.tick(reserve,now);
        if(equipped||!dark||wet||npc.isUsingItem())return;
        if(!Torches.is(reserve)&&!reserve.is(ModItems.UNLIT_TORCH)){
            search:for(var bag:bags())for(int i=0;i<bag.getContainerSize();i++)if(Torches.is(bag.getItem(i))||bag.getItem(i).is(ModItems.UNLIT_TORCH)){var replacement=bag.removeItem(i,1);stow(reserve);reserve=replacement;break search;}
        }
        if(reserve.is(ModItems.UNLIT_TORCH))reserve=Torches.igniteUnlit(reserve,now);
        if(!Torches.is(reserve))return;
        Torches.start(reserve);previous=npc.getOffhandItem();previousLeft=npc.getMainArm()==HumanoidArm.LEFT;npc.setLeftHanded(false);npc.setItemSlot(EquipmentSlot.OFFHAND,reserve);reserve=ItemStack.EMPTY;equipped=true;
    }
    /** Restore the actual displaced hand and add the sole spare to normal corpse-owned stock. */
    public void drain(){suspend();stow(reserve);reserve=ItemStack.EMPTY;if(!previous.isEmpty()){stow(previous);previous=ItemStack.EMPTY;}}
    public void save(ValueOutput out){out.putBoolean("PrimitiveNightLightReady",ready);out.putBoolean("PrimitiveNightLightEquipped",equipped);out.putBoolean("PrimitiveNightLightPreviousLeft",previousLeft);out.store("PrimitiveNightLightReserve",ItemStack.OPTIONAL_CODEC,reserve);out.store("PrimitiveNightLightPrevious",ItemStack.OPTIONAL_CODEC,previous);}
    public void load(ValueInput in){ready=in.getBooleanOr("PrimitiveNightLightReady",false);equipped=in.getBooleanOr("PrimitiveNightLightEquipped",false);previousLeft=in.getBooleanOr("PrimitiveNightLightPreviousLeft",false);reserve=in.read("PrimitiveNightLightReserve",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);previous=in.read("PrimitiveNightLightPrevious",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);next=0;}
}
