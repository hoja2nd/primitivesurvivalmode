package dev.primitivesurvival.storage;

import dev.primitivesurvival.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class MaterialPouchMenu extends AbstractContainerMenu {
    private final Container pouch;
    public static final int PAGE_SIZE = 27;
    private final DataSlot page = DataSlot.standalone();
    public MaterialPouchMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(MaterialPouch.SIZE)); }
    public MaterialPouchMenu(int id, Inventory inventory, Container pouch) {
        super(ModMenus.POUCH, id); this.pouch = pouch;
        for(int i = 0; i < MaterialPouch.SIZE; i++) addSlot(new Slot(pouch, i, 8 + i % 9 * 18, 18 + i % PAGE_SIZE / 9 * 18) {
            @Override public boolean isActive() { return getContainerSlot() / PAGE_SIZE == page.get(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
        });
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlot(page);
    }
    public int page() { return page.get(); }
    @Override public boolean clickMenuButton(Player player, int button) {
        if(button < 0 || button > 1 || !stillValid(player)) return false;
        resetQuickCraft(); page.set(button); broadcastChanges(); return true;
    }
    @Override public boolean stillValid(Player player) { return player.isAlive(); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if(index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var before = stack.copy();
        if(stack.isEmpty() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        if(index < 54) { if(!moveItemStackTo(stack, 54, 90, false)) return ItemStack.EMPTY; }
        else { MaterialPouch.insert(pouch, stack); if(stack.getCount() == before.getCount()) return ItemStack.EMPTY; }
        if(stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return before;
    }
}
