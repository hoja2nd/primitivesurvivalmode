package dev.primitivesurvival.brewing;

import dev.primitivesurvival.ModMenus;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class BrewingMenu extends AbstractContainerMenu {
    public final Container contents;public final ContainerData data;
    public BrewingMenu(int id,Inventory inv){this(id,inv,new SimpleContainer(BrewingBlockEntity.SIZE),new SimpleContainerData(4));}
    public BrewingMenu(int id,Inventory inv,Container container,ContainerData data){
        super(ModMenus.BREWING,id);contents=container;this.data=data;
        for(int i=0;i<9;i++)addSlot(new Slot(container,i,26+i%3*18,23+i/3*18));
        addSlot(new Slot(container,9,136,33){@Override public boolean mayPlace(ItemStack s){return false;}});
        addSlot(new Slot(container,10,136,68){@Override public boolean mayPlace(ItemStack s){return false;}});
        addStandardInventorySlots(inv,8,142);addDataSlots(data);
    }
    public String station(){return data.get(0)==1?"copper_still":"fermentation_vat";}
    @Override public boolean stillValid(Player p){return contents.stillValid(p);}
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);var stack=slot.getItem();var before=stack.copy();
        if(stack.isEmpty())return ItemStack.EMPTY;
        if(index<11){if(!moveItemStackTo(stack,11,47,true))return ItemStack.EMPTY;}
        else if(!moveItemStackTo(stack,0,9,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,stack);return before;
    }
}
