package dev.primitivesurvival.metallurgy;

import dev.primitivesurvival.ModMenus;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

public final class DistillerMenu extends AbstractContainerMenu {
    private final Container contents;
    public DistillerMenu(int id,Inventory inventory){this(id,inventory,new SimpleContainer(2));}
    public DistillerMenu(int id,Inventory inventory,Container contents){
        super(ModMenus.DISTILLER,id);this.contents=contents;
        addSlot(new Slot(contents,0,44,35){@Override public boolean mayPlace(ItemStack stack){return stack.is(Items.GLASS_BOTTLE);}});
        addSlot(new Slot(contents,1,116,35){@Override public boolean mayPlace(ItemStack stack){return false;}});
        addStandardInventorySlots(inventory,8,84);
    }
    @Override public boolean stillValid(Player player){return contents.stillValid(player);}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;
        var slot=slots.get(index);var stack=slot.getItem();var before=stack.copy();
        if(stack.isEmpty())return ItemStack.EMPTY;
        if(index<2){if(!moveItemStackTo(stack,2,38,true))return ItemStack.EMPTY;}
        else if(!stack.is(Items.GLASS_BOTTLE)||!moveItemStackTo(stack,0,1,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return before;
    }
}
