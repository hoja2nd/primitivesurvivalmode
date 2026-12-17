package dev.primitivesurvival.furnace;

import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.storage.MaterialPouchMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The same furnace menu owns both lower inventory views and the shared cursor stack. */
public abstract class FurnaceInventoryMenu extends AbstractContainerMenu {
    public static final int POUCH_PAGES = MaterialPouch.SIZE / MaterialPouchMenu.PAGE_SIZE;
    private static final int COLUMNS = 9;
    private final DataSlot inventoryView = DataSlot.standalone();
    private int inventoryStart;
    private int pouchStart;

    protected FurnaceInventoryMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    protected final void addFurnaceInventory(Inventory inventory, int left, int top) {
        inventoryStart = slots.size();
        for (int cell = 0; cell < MaterialPouchMenu.PAGE_SIZE; cell++) {
            addSlot(new ViewSlot(inventory, cell + COLUMNS, left + cell % COLUMNS * 18, top + cell / COLUMNS * 18, 0));
        }
        for (int cell = 0; cell < COLUMNS; cell++) {
            addSlot(new ViewSlot(inventory, cell, left + cell * 18, top + 58, 0));
        }

        pouchStart = slots.size();
        Container pouch = inventory.player instanceof ServerPlayer owner ? MaterialPouch.get(owner) : new SimpleContainer(MaterialPouch.SIZE);
        for (int cell = 0; cell < MaterialPouch.SIZE; cell++) {
            int pageCell = cell % MaterialPouchMenu.PAGE_SIZE;
            addSlot(new ViewSlot(pouch, cell, left + pageCell % COLUMNS * 18, top + pageCell / COLUMNS * 18,
                cell / MaterialPouchMenu.PAGE_SIZE + 1));
        }
        addDataSlot(inventoryView);
    }

    private DataSlot soulHeat;
    protected final void syncHeat(net.minecraft.world.level.block.entity.BlockEntity furnace) {
        soulHeat=addDataSlot(furnace==null ? DataSlot.standalone() : new DataSlot() {
            @Override public int get(){return furnace.getBlockState().getValueOrElse(NetherHeat.SOUL,false)?1:0;}
            @Override public void set(int value){}
        });
    }
    public final boolean soulHeat(){return soulHeat.get()!=0;}

    public final int inventoryView() {
        return inventoryView.get();
    }

    @Override
    public final boolean clickMenuButton(Player player, int view) {
        if (view < 0 || view > POUCH_PAGES || player.isSpectator() || !stillValid(player)) return false;
        resetQuickCraft();
        inventoryView.set(view);
        broadcastChanges();
        return true;
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (slot >= inventoryStart && slot < slots.size() && !getSlot(slot).isActive()) return;
        super.clicked(slot, button, input, player);
    }

    protected final boolean moveToVisibleInventory(ItemStack stack) {
        int view = inventoryView();
        if (view == 0) return moveItemStackTo(stack, inventoryStart, pouchStart, false);
        int first = pouchStart + (view - 1) * MaterialPouchMenu.PAGE_SIZE;
        return moveItemStackTo(stack, first, first + MaterialPouchMenu.PAGE_SIZE, false);
    }

    private final class ViewSlot extends Slot {
        private final int view;

        private ViewSlot(Container container, int slot, int x, int y, int view) {
            super(container, slot, x, y);
            this.view = view;
        }

        @Override public boolean isActive() { return inventoryView() == view; }
        @Override public boolean mayPlace(ItemStack stack) { return isActive(); }
        @Override public boolean mayPickup(Player player) { return isActive(); }
    }
}
