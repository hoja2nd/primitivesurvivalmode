package dev.primitivesurvival.tribes;

import dev.primitivesurvival.ModMenus;
import dev.primitivesurvival.storage.MaterialPouch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Two owned escrow trays. Cursor ownership is authoritative, including death and cancellation. */
public final class TradeMenu extends AbstractContainerMenu {
    public static final int NPC_START=90,GIVE_START=108,TAKE_START=118,END=128;
    private final TradePartner npc;
    private final Player owner;
    private final Container pouch,npcStock;
    public final SimpleContainer give=new SimpleContainer(10),take=new SimpleContainer(10);
    private final ContainerData data=new SimpleContainerData(3);
    private boolean npcCursor,closed,locked;
    private long nextExchange;
    public TradeMenu(int id,Inventory inventory){this(id,inventory,null);}
    public TradeMenu(int id,Inventory inventory,TradePartner npc){
        super(ModMenus.TRIBE_TRADE,id);this.npc=npc;owner=inventory.player;pouch=owner instanceof ServerPlayer p?MaterialPouch.get(p):new SimpleContainer(54);npcStock=npc==null?new SimpleContainer(18):npc.stock();locked=npc==null||(npc instanceof TribeNpc tribal?tribal.acquireTrader(owner):npc.acquireTrader(owner.getUUID()));
        for(int i=0;i<27;i++)addSlot(new Slot(inventory,i+9,8+i%9*18,35+i/9*18){@Override public boolean isActive(){return page()==0;}});
        for(int i=0;i<9;i++)addSlot(new Slot(inventory,i,8+i*18,94));
        for(int i=0;i<54;i++){int section=1+i/27;addSlot(new Slot(pouch,i,8+i%9*18,35+(i%27)/9*18){@Override public boolean isActive(){return page()==section;}});}
        for(int i=0;i<18;i++)addSlot(new Slot(npcStock,i,246+i%6*18,35+i/6*18){@Override public boolean mayPlace(ItemStack s){return false;}});
        for(int i=0;i<10;i++)addSlot(new Slot(give,i,250+i%5*18,130+i/5*18));
        for(int i=0;i<10;i++)addSlot(new Slot(take,i,40+i%5*18,130+i/5*18){@Override public boolean mayPlace(ItemStack s){return false;}});
        if (locked && npc instanceof dev.primitivesurvival.dimensions.PiglinMarket.Partner pig)
            pig.primitive$inventory().menu=this;
        data.set(2,npc instanceof TribeNpc?1:0);addDataSlots(data);if(!locked)data.set(0,7);
    }
    public boolean holds(TradePartner target){return npc==target&&locked&&!closed;}
    /** Autosaves must include goods temporarily held by the merchant's tray or cursor. */
    public SimpleContainer ownedStock() {
        var copy=new SimpleContainer(npcStock.getContainerSize());
        for (int i=0;i<copy.getContainerSize();i++) copy.setItem(i,npcStock.getItem(i).copy());
        for (int i=0;i<take.getContainerSize();i++) MaterialPouch.insert(copy,take.getItem(i).copy());
        if (npcCursor) MaterialPouch.insert(copy,getCarried().copy());
        return copy;
    }
    public void closeTrade(){if (!closed && owner.containerMenu==this && owner instanceof ServerPlayer p) p.closeContainer();}
    public Container npcStock(){return npcStock;}
    public boolean canRecruit(){return data.get(2)==1;}
    public int status(){return data.get(0);}
    public int page(){return data.get(1);}
    public static int inventorySlot(int index){return index<9?27+index:index-9;}
    @Override public boolean stillValid(Player p){return !closed&&locked&&p==owner&&p.isAlive()&&!p.isSpectator()&&(npc==null||npc.tradeAllowed(p)&&p.isWithinEntityInteractionRange(npc.entity(),4));}
    private boolean theirs(int index){return index>=NPC_START&&index<GIVE_START||index>=TAKE_START;}
    private void changed(){if(npc!=null&&locked)data.set(0,CampMarket.judgement(npc,give,take,owner));broadcastChanges();}
    @Override public boolean clickMenuButton(Player p,int id){
        if(!(p instanceof ServerPlayer player)||player.containerMenu!=this||!stillValid(p))return false;
        if(id==3&&npc instanceof TribeNpc tribal){player.closeContainer();MercenaryMenu.open(player,tribal);return true;}
        if(id==1){player.closeContainer();return true;}
        if(id==2){data.set(1,(page()+1)%3);broadcastChanges();return true;}
        if(id!=0||!getCarried().isEmpty()||player.level().getGameTime()<nextExchange)return false;
        nextExchange=player.level().getGameTime()+4;
        int result=CampMarket.exchange(player,npc,give,take,player.getRandom()::nextDouble);
        data.set(0,result);broadcastChanges();if(result==3)player.closeContainer();return result==6;
    }
    @Override public void clicked(int index,int button,ContainerInput input,Player p){
        if(!stillValid(p)||index<0||index>=slots.size()||!slots.get(index).isActive()||button<0||button>1)return;
        if(input==ContainerInput.QUICK_MOVE){quickMoveStack(p,index);return;}
        if(input!=ContainerInput.PICKUP)return;
        var slot=slots.get(index);boolean their=theirs(index),source=index<GIVE_START;
        if(getCarried().isEmpty()){
            if(!slot.hasItem())return;
            if(button==1){var original=slot.getItem();var moving=original.split(1);if(source)MaterialPouch.insert(their?take:give,moving);else returnStack(p,moving,their);if(!moving.isEmpty())original.grow(moving.getCount());if(original.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();}
            else {setCarried(slot.remove(slot.getItem().getCount()));npcCursor=their;slot.setChanged();}
        }else {
            if(npcCursor!=their)return;
            var carried=getCarried();var existing=slot.getItem();
            if(!existing.isEmpty()&&!ItemStack.isSameItemSameComponents(existing,carried))return;
            int count=Math.min(button==1?1:carried.getCount(),Math.max(0,carried.getMaxStackSize()-existing.getCount()));if(count==0)return;
            if(existing.isEmpty())slot.setByPlayer(carried.split(count));else {existing.grow(count);carried.shrink(count);slot.setChanged();}
            if(carried.isEmpty()){setCarried(ItemStack.EMPTY);npcCursor=false;}
        }
        changed();
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(!stillValid(p)||index<0||index>=END||!slots.get(index).isActive()||!getCarried().isEmpty())return ItemStack.EMPTY;
        var slot=slots.get(index);var moving=slot.getItem();var before=moving.copy();if(moving.isEmpty())return ItemStack.EMPTY;
        if(index<GIVE_START)MaterialPouch.insert(theirs(index)?take:give,moving);else returnStack(p,moving,theirs(index));
        if(moving.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();changed();return before;
    }
    private void returnStack(Player p,ItemStack item,boolean theirs){
        if(theirs){if(npc==null||!npc.entity().isRemoved())MaterialPouch.insert(npcStock,item);}
        else {
            var inventory=new SimpleContainer(36);for(int i=0;i<36;i++)inventory.setItem(i,p.getInventory().getItem(i).copy());MaterialPouch.insert(inventory,item);for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory.getItem(i));
            if(!item.isEmpty())MaterialPouch.insert(pouch,item);
        }
    }
    @Override public void removed(Player p){
        if(closed)return;closed=true;
        if(p instanceof ServerPlayer server){
            if(npcCursor&&!getCarried().isEmpty()){var item=getCarried();returnStack(p,item,true);if(!item.isEmpty())npc.entity().spawnAtLocation(server.level(),item.copy());setCarried(ItemStack.EMPTY);}
            for(int i=0;i<take.getContainerSize();i++){var item=take.removeItemNoUpdate(i);returnStack(p,item,true);if(!item.isEmpty())npc.entity().spawnAtLocation(server.level(),item);}
            for(int i=0;i<give.getContainerSize();i++){var item=give.removeItemNoUpdate(i);if(p.isAlive())returnStack(p,item,false);if(!item.isEmpty())p.drop(item,false,net.minecraft.util.Prediction.SERVER_ONLY);}
            if(npc!=null)npc.releaseTrader(p.getUUID());
        }
        super.removed(p);
    }
}
