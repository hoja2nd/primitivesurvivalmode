package dev.primitivesurvival.metallurgy;

import dev.primitivesurvival.*;
import dev.primitivesurvival.furnace.FurnaceInventoryMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

public final class FacilityMenu extends FurnaceInventoryMenu {
    public final FacilityBlockEntity facility;
    private final ContainerData data;
    public FacilityMenu(int id,Inventory inventory) { this(id,inventory,new SimpleContainer(FacilityBlockEntity.SIZE),new SimpleContainerData(12),null); }
    public FacilityMenu(int id,Inventory inventory,FacilityBlockEntity be) { this(id,inventory,be,be.data,be); }
    private FacilityMenu(int id,Inventory inventory,Container contents,ContainerData data,FacilityBlockEntity be) {
        super(ModMenus.FACILITY,id); this.facility=be; this.data=data;
        for(int i=0;i<9;i++) {
            final int index=i;
            addSlot(new Slot(contents,i,44+i%3*18,18+i/3*18) {
                @Override public boolean isActive() { return large() || index==4; }
                @Override public boolean mayPlace(ItemStack s) { return isActive() && !Embers.is(s); }
                @Override public boolean mayPickup(Player p) { return isActive(); }
            });
        }
        addSlot(new Slot(contents,9,126,36) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public void onTake(Player player,ItemStack stack){if(be!=null&&player instanceof ServerPlayer owner)be.award(owner);super.onTake(player,stack);}
        });
        for(int i=10;i<20;i++) {
            final int index=i;
            addSlot(new Slot(contents,i,26+(i-10)%5*18,82+(i-10)/5*18) {
                @Override public boolean isActive() { return large() || index<15; }
                @Override public boolean mayPlace(ItemStack s) {
                    if(!isActive())return false;
                    if(Embers.is(s)) { for(int j=10;j<(large()?20:15);j++)if(Embers.is(contents.getItem(j)))return false;return true; }
                    return dev.primitivesurvival.furnace.PrimitiveFurnaces.acceptsFuel(inventory.player.level(),s);
                }
                @Override public boolean mayPickup(Player p) { return isActive() && !(lit() && Embers.is(getItem())); }
            });
        }
        addSlot(new Slot(contents,20,134,82) {
            @Override public boolean isActive(){return large();}
            @Override public boolean mayPlace(ItemStack s){return large()&&dev.primitivesurvival.crafting.ToolFunctions.of(s).contains("bellows");}
            @Override public boolean mayPickup(Player p){return isActive();}
        });
        addSlot(new Slot(contents,21,134,100) {
            @Override public boolean isActive(){return large()&&!getItem().isEmpty();} // Recovery only for legacy saves.
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public boolean mayPickup(Player player){return isActive();}
        });
        addDataSlots(data); addFurnaceInventory(inventory,8,140); syncHeat(be);
    }
    public boolean large(){return station()!=Facilities.SMALL;}
    public int station() { return data.get(0); }
    public String stationName() { return Facilities.STATIONS[Math.max(Facilities.SMALL,Math.min(Facilities.LARGE,station()))]; }
    public boolean lit() { return data.get(1)>0; }
    public int progress() { return data.get(3)>0 ? Math.min(24,data.get(2)*24/data.get(3)) : 0; }
    public boolean brewingPot(){return data.get(5)==1;}
    public int mashProgress(){return data.get(8)>0?Math.min(48,data.get(6)*48/data.get(8)):0;}
    public int fermentProgress(){return data.get(9)>0?Math.min(48,data.get(7)*48/data.get(9)):0;}
    public boolean vinegarStage(){return data.get(10)==1;}
    public int vinegarProgress(){return Math.clamp(data.get(11),0,48);}
    @Override public boolean stillValid(Player p) { return p.isAlive() && (facility == null || facility.stillValid(p)); }
    @Override public void clicked(int slot,int button,ContainerInput input,Player player) {
        if(slot>=10 && slot<(large()?20:15) && lit() && Embers.is(getSlot(slot).getItem())) {
            if(player instanceof ServerPlayer p) {
                var copy=new ItemStack(ModItems.EMBER); Embers.resume(copy,p.level());
                if(input==ContainerInput.PICKUP && getCarried().isEmpty()) setCarried(copy);
                else if(input==ContainerInput.QUICK_MOVE) p.getInventory().add(copy);
                else if(input==ContainerInput.THROW) p.drop(copy,false,net.minecraft.util.Prediction.SERVER_ONLY);
                else if(input==ContainerInput.SWAP && button>=0 && button<9 && p.getInventory().getItem(button).isEmpty())p.getInventory().setItem(button,copy);
                EmberCopies.changed(this,p);
                broadcastChanges();
            }
            return;
        }
        super.clicked(slot,button,input,player);
    }
    @Override public ItemStack quickMoveStack(Player p,int index) {
        if(index<0 || index>=slots.size()) return ItemStack.EMPTY;
        var slot=slots.get(index); var stack=slot.getItem(); var before=stack.copy();
        if(stack.isEmpty() || !slot.isActive() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        if(index<FacilityBlockEntity.SIZE) { if(!moveToVisibleInventory(stack)) return ItemStack.EMPTY; }
        else if(dev.primitivesurvival.furnace.PrimitiveFurnaces.acceptsFuel(p.level(),stack)) {
            if(!moveItemStackTo(stack,10,large()?20:15,false)) return ItemStack.EMPTY;
        } else if(dev.primitivesurvival.crafting.ToolFunctions.of(stack).contains("bellows") && large()) {
            if(!moveItemStackTo(stack,20,21,false))return ItemStack.EMPTY;
        } else if(!dev.primitivesurvival.crafting.ToolFunctions.of(stack).isEmpty()) {
            return ItemStack.EMPTY;
        } else if(!moveItemStackTo(stack,large()?0:4,large()?9:5,false)) return ItemStack.EMPTY;
        if(stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged(); slot.onTake(p,stack); return before;
    }
}
