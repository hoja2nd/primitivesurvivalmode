package dev.primitivesurvival.furnace;

import dev.primitivesurvival.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.server.level.ServerPlayer;

public final class PrimitiveFurnaceMenu extends FurnaceInventoryMenu {
    private final Container container;
    private final ContainerData data;
    private final FurnaceBlockEntity furnace;
    public PrimitiveFurnaceMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(12), new SimpleContainerData(4), null); }
    public PrimitiveFurnaceMenu(int id, Inventory inventory, FurnaceBlockEntity furnace) { this(id, inventory, furnace, ((FurnaceAccess)furnace).primitive$data(), furnace); }
    private PrimitiveFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data, FurnaceBlockEntity furnace) {
        super(ModMenus.FURNACE, id); this.container = container; this.data = data; this.furnace = furnace;
        addSlot(new Slot(container, 0, 48, 24) {
            @Override public boolean mayPlace(ItemStack stack) { return PrimitiveFurnaces.canPlace(container, 0, stack); }
        });
        addSlot(new FurnaceResultSlot(inventory.player, container, 2, 126, 24));
        for(int i = 0; i < 10; i++) addSlot(new Slot(container, PrimitiveFurnaces.FUEL_SLOTS[i], 40 + i % 5 * 18, 66 + i / 5 * 18) {
            @Override public boolean mayPlace(ItemStack stack) { return PrimitiveFurnaces.canPlace(container, getContainerSlot(), stack,inventory.player.level()); }
            @Override public boolean mayPickup(Player player) { return !(lit() && Embers.is(getItem())); }
        });
        addDataSlots(data); addFurnaceInventory(inventory, 8, 126); syncHeat(furnace);
    }
    public FurnaceBlockEntity furnace() { return furnace; }
    public boolean lit() { return data.get(0) > 0; }
    public int progress() { return data.get(3) <= 0 ? 0 : Math.min(24, data.get(2) * 24 / data.get(3)); }
    @Override public boolean stillValid(Player player) { return player.isAlive() && (furnace == null || furnace.stillValid(player)); }
    @Override public void clicked(int index, int button, ContainerInput type, Player player) {
        if(index >= 2 && index < 12 && lit() && Embers.is(slots.get(index).getItem())) {
            if(!(player instanceof ServerPlayer p)) return;
            var copy = new ItemStack(ModItems.EMBER); Embers.resume(copy, p.level());
            if(type == ContainerInput.PICKUP && getCarried().isEmpty()) setCarried(copy);
            else if(type == ContainerInput.QUICK_MOVE) p.getInventory().add(copy);
            else if(type == ContainerInput.THROW) player.drop(copy, false, net.minecraft.util.Prediction.SERVER_ONLY);
            else if(type == ContainerInput.SWAP && button >= 0 && button < 9 && player.getInventory().getItem(button).isEmpty()) player.getInventory().setItem(button, copy);
            EmberCopies.changed(this,p);broadcastChanges(); return;
        }
        super.clicked(index, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if(index<0 || index>=slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var before = stack.copy();
        if(stack.isEmpty() || !slot.isActive() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        if(index < 12) {
            if(!moveToVisibleInventory(stack)) return ItemStack.EMPTY;
            if(index == 1) slot.onQuickCraft(stack, before);
        } else if(PrimitiveFurnaces.acceptsFuel(player.level(),stack)) {
            if(!moveItemStackTo(stack, 2, 12, false)) return ItemStack.EMPTY;
        } else if(!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if(stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return before;
    }
}
