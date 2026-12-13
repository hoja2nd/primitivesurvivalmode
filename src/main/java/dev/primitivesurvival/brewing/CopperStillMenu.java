package dev.primitivesurvival.brewing;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.ModMenus;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

public final class CopperStillMenu extends AbstractContainerMenu {
    private final Container contents;public final ContainerData data;public final BrewingBlockEntity still;
    public CopperStillMenu(int id,Inventory inv){this(id,inv,new SimpleContainer(BrewingBlockEntity.SIZE),new SimpleContainerData(5),null);}
    public CopperStillMenu(int id,Inventory inv,BrewingBlockEntity be){this(id,inv,be,be.tankData,be);}
    private CopperStillMenu(int id,Inventory inv,Container contents,ContainerData data,BrewingBlockEntity be){
        super(ModMenus.COPPER_STILL,id);this.contents=contents;this.data=data;still=be;
        addSlot(new Slot(new SimpleContainer(1),0,44,72){@Override public boolean mayPlace(ItemStack s){return false;}@Override public boolean mayPickup(Player p){return false;}});
        addSlot(new Slot(contents,BrewingBlockEntity.GLASS,44,25){@Override public boolean mayPlace(ItemStack s){return s.is(Items.GLASS_BOTTLE);}});
        addSlot(new Slot(contents,9,116,25){@Override public boolean mayPlace(ItemStack s){return false;}});
        addStandardInventorySlots(inv,8,119);addDataSlots(data);
    }
    @Override public boolean stillValid(Player p){return p.isAlive()&&contents.stillValid(p);}
    @Override public void clicked(int index,int button,ContainerInput type,Player p){
        if(index==0){
            if(still!=null&&still.stillValid(p)){
                if(type==ContainerInput.PICKUP&&PotBrews.pot(getCarried())){
                    if(still.pour(getCarried()))setCarried(new ItemStack(ModItems.FIRED_POT));
                }else if(type==ContainerInput.SWAP&&(button>=0&&button<9||button==40)){
                    var held=button==40?p.getOffhandItem():p.getInventory().getItem(button);
                    if(still.pour(held)){if(button==40)p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.FIRED_POT));else p.getInventory().setItem(button,new ItemStack(ModItems.FIRED_POT));}
                }
                p.getInventory().setChanged();broadcastChanges();
            }return;
        }
        super.clicked(index,button,type,p);
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(index<1||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);var s=slot.getItem();var old=s.copy();if(s.isEmpty())return ItemStack.EMPTY;
        if(index>=3&&PotBrews.pot(s)){
            if(still==null||!still.stillValid(p)||!still.pour(s))return ItemStack.EMPTY;slot.setByPlayer(new ItemStack(ModItems.FIRED_POT));broadcastChanges();return old;
        }
        if(index<3){if(!moveItemStackTo(s,3,39,true))return ItemStack.EMPTY;}
        else if(!s.is(Items.GLASS_BOTTLE)||!moveItemStackTo(s,1,2,false))return ItemStack.EMPTY;
        if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,s);return old;
    }
}
