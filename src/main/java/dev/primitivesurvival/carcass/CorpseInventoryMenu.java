package dev.primitivesurvival.carcass;

import dev.primitivesurvival.ModMenus;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Native slot transactions share one corpse container across every viewer. No butchering. */
public final class CorpseInventoryMenu extends AbstractContainerMenu {
    private final CarcassEntity corpse;
    private final Player owner;
    private final ContainerData data;
    public static final int TOOTH_CELL=35,TOOTH_BUTTON=0;
    public CorpseInventoryMenu(int id,Inventory inventory){this(id,inventory,null);}
    public CorpseInventoryMenu(int id,Inventory inventory,CarcassEntity corpse){
        super(ModMenus.CORPSE_INVENTORY,id);this.corpse=corpse;owner=inventory.player;Container contents=corpse==null?new SimpleContainer(36):corpse;
        data=corpse==null?new SimpleContainerData(2):new ContainerData(){public int get(int i){return i==0?corpse.toothAvailable()&&corpse.getItem(TOOTH_CELL).isEmpty()?1:0:dev.primitivesurvival.tribes.MolarReputation.hammer(owner).isEmpty()?0:1;}public void set(int i,int v){}public int getCount(){return 2;}};
        for(int i=0;i<36;i++)addSlot(new Slot(contents,i,8+i%9*18,18+i/9*18){@Override public boolean mayPlace(ItemStack item){return false;}});
        addStandardInventorySlots(inventory,8,104);
        addDataSlots(data);
    }
    public boolean holds(CarcassEntity body){return corpse==body;}
    public boolean hasTooth(){return data.get(0)==1;}
    public boolean hasHammer(){return data.get(1)==1;}
    @Override public boolean stillValid(Player p){return p==owner&&p.isAlive()&&!p.isSpectator()&&(corpse==null||corpse.humanoid()&&corpse.stillValid(p));}
    @Override public boolean clickMenuButton(Player p,int id){if(id!=TOOTH_BUTTON||!(p instanceof net.minecraft.server.level.ServerPlayer player)||p.containerMenu!=this||!stillValid(p)||corpse==null)return false;boolean taken=corpse.collectTooth(player);broadcastChanges();return taken;}
    @Override public void clicked(int slot,int button,ContainerInput input,Player p){if(stillValid(p))super.clicked(slot,button,input,p);}
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(!stillValid(p)||index<0||index>=36)return ItemStack.EMPTY;var slot=slots.get(index);var stack=slot.getItem();var copy=stack.copy();
        if(stack.isEmpty()||!moveItemStackTo(stack,36,72,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,copy);return copy;
    }
}
