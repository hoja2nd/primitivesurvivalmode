package dev.primitivesurvival.carcass;
import dev.primitivesurvival.ModMenus;
import dev.primitivesurvival.storage.MaterialPouch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class CarcassMenu extends AbstractContainerMenu {
    private final CarcassEntity corpse;private final ContainerData data;
    public CarcassMenu(int id,Inventory inventory){this(id,inventory,new SimpleContainer(36),new SimpleContainerData(2),null);}
    public CarcassMenu(int id,Inventory inventory,CarcassEntity corpse){this(id,inventory,corpse,new ContainerData(){
        public int get(int i){return i==0?(int)Math.max(0,Math.min(6000,corpse.expires-inventory.player.level().getGameTime())):Carcasses.knife(inventory.player).isEmpty()?0:1;}
        public void set(int i,int value){}public int getCount(){return 2;}
    },corpse);}
    private CarcassMenu(int id,Inventory inventory,Container contents,ContainerData data,CarcassEntity corpse){
        super(ModMenus.CARCASS,id);this.corpse=corpse;this.data=data;
        for(int i=0;i<36;i++)addSlot(new Slot(contents,i,8+i%9*18,18+i/9*18){
            @Override public boolean mayPlace(ItemStack item){return false;}
            @Override public boolean mayPickup(Player p){return p instanceof ServerPlayer? !Carcasses.knife(p).isEmpty():data.get(1)==1;}
            @Override public void onTake(Player p,ItemStack item){if(getContainerSlot()==1&&corpse!=null)corpse.woolTaken();if((getContainerSlot()<2||getContainerSlot()==4||getContainerSlot()==5||getContainerSlot()==dev.primitivesurvival.equipment.TrophyFurs.CARCASS_SLOT)&&p instanceof ServerPlayer server)Carcasses.wearKnife(server);super.onTake(p,item);}
        });addStandardInventorySlots(inventory,8,104);addDataSlots(data);
    }
    public int remainingSeconds(){return data.get(0)/20;}public boolean hasKnife(){return data.get(1)==1;}
    @Override public boolean stillValid(Player p){return p.isAlive()&&(corpse==null||corpse.stillValid(p)&&!Carcasses.knife(p).isEmpty());}
    @Override public void clicked(int slot,int button,ContainerInput input,Player p){
        // Recheck every packet, including swap/pick-all, before a stale menu can extract bones.
        if(!stillValid(p))return;
        int previous=getCarried().getCount();
        super.clicked(slot,button,input,p);
        if(input==ContainerInput.PICKUP&&slot>=0&&slot<36&&p instanceof ServerPlayer owner){
            var carried=getCarried();
            int taken=carried.getCount()-previous;
            if(taken>0){
                var acquired=carried.copyWithCount(taken);
                MaterialPouch.topUp(owner,acquired);
                carried.shrink(taken-acquired.getCount());
                if(carried.isEmpty())setCarried(ItemStack.EMPTY);
            }
        }
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(!stillValid(p)||index<0||index>=36)return ItemStack.EMPTY;var slot=slots.get(index);var item=slot.getItem();var before=item.copy();
        if(item.isEmpty()||!slot.mayPickup(p))return ItemStack.EMPTY;
        if(p instanceof ServerPlayer owner)MaterialPouch.topUp(owner,item);
        if(!item.isEmpty())moveItemStackTo(item,36,72,false);
        if(item.getCount()==before.getCount())return ItemStack.EMPTY;
        if(item.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,item);return before;
    }
}
