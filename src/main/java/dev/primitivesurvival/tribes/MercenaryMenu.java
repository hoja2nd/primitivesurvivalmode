package dev.primitivesurvival.tribes;
import dev.primitivesurvival.ModMenus;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** A menu action never carries client-supplied ownership, price or target information. */
public final class MercenaryMenu extends AbstractContainerMenu {
    public static final int MERCENARY_X = 140;
    private static final int MERCENARY_Y = 22;
    private static final List<EquipmentSlot> GEAR = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final int[] GEAR_CELLS = {0, 3, 4, 5, 6, 7};
    private static final int[] PACK_CELLS = {1, 2, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17};
    private final TribeNpc npc;private final Player viewer;private final ContainerData data;private final boolean locked;private int status;
    public MercenaryMenu(int id,Inventory inventory){this(id,inventory,null);}
    public MercenaryMenu(int id,Inventory inventory,TribeNpc npc){
        super(ModMenus.MERCENARY,id);this.npc=npc;viewer=inventory.player;locked=npc==null||npc.acquireTrader(viewer);
        data=npc==null?new SimpleContainerData(6):new ContainerData(){
            public int get(int i){return switch(i){case 0->Mercenaries.price(npc).total()&65535;case 1->Mercenaries.price(npc).total()>>>16;case 2->!npc.hired()?0:viewer.getUUID().equals(npc.employer())?1:2;case 3->npc.commandMode();case 4->MercenaryRoster.get((net.minecraft.server.level.ServerLevel)npc.level()).count(viewer.getUUID());case 5->status;default->0;};}
            public void set(int i,int value){}public int getCount(){return 6;}
        };
        if(npc==null)data.set(2,-1);
        addDataSlots(data);

        var equipment = new SimpleContainer(GEAR.size());
        for (int i = 0; i < GEAR.size(); i++) {
            EquipmentSlot equipped = GEAR.get(i);
            int cell = GEAR_CELLS[i];
            addSlot(new Slot(equipment, i, MERCENARY_X + cell % 9 * 18, MERCENARY_Y + cell / 9 * 18) {
                @Override public boolean isActive() { return state()==1; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player p) { return isActive() && (npc==null || !npc.drinkingMedicine()); }
                @Override public ItemStack getItem() {
                    if (npc==null) return super.getItem();
                    return state()==1 ? npc.getItemBySlot(equipped) : ItemStack.EMPTY;
                }
                @Override public void set(ItemStack stack) {
                    if (npc==null) super.set(stack);
                    else {
                        if (npc.isUsingItem() && npc.getUseItem()==npc.getItemBySlot(equipped)) npc.stopUsingItem();
                        npc.setItemSlot(equipped, stack);
                    }
                }
                @Override public ItemStack remove(int amount) {
                    if (npc==null) return super.remove(amount);
                    var stack = getItem();
                    if (stack.isEmpty() || amount<=0) return ItemStack.EMPTY;
                    if (npc.isUsingItem() && npc.getUseItem()==stack) npc.stopUsingItem();
                    var taken = stack.split(amount);
                    set(stack.isEmpty() ? ItemStack.EMPTY : stack);
                    return taken;
                }
            });
        }
        var pack = npc==null ? new SimpleContainer(MercenaryEquipment.PACK_SIZE) : npc.mercenaryInventory();
        for (int i = 0; i < pack.getContainerSize(); i++) {
            int cell = PACK_CELLS[i];
            addSlot(new Slot(pack, i, MERCENARY_X + cell % 9 * 18, MERCENARY_Y + cell / 9 * 18) {
                @Override public boolean isActive() { return state()==1; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public ItemStack getItem() { return npc==null || state()==1 ? super.getItem() : ItemStack.EMPTY; }
            });
        }
    }
    public static void open(ServerPlayer p,TribeNpc npc){if(npc.isAlive()&&!npc.isRemoved()&&!npc.barbarian()&&(npc.hired()?p.getUUID().equals(npc.employer()):npc.tradeAllowed(p))&&p.isWithinEntityInteractionRange(npc,4))p.openMenu(new SimpleMenuProvider((id,inv,owner)->new MercenaryMenu(id,inv,npc),Component.translatable("primitive.mercenary.title")));}
    public int price(){return data.get(0)&65535|(data.get(1)&65535)<<16;}public int state(){return data.get(2);}public int mode(){return data.get(3);}public int count(){return data.get(4);}public int status(){return data.get(5);}
    @Override public boolean stillValid(Player p){return locked&&p==viewer&&p.isAlive()&&!p.isSpectator()&&(npc==null||npc.isAlive()&&!npc.isRemoved()&&p.isWithinEntityInteractionRange(npc,4)&&(npc.hired()?p.getUUID().equals(npc.employer()):npc.tradeAllowed(p)));}
    @Override public void removed(Player p){if(npc!=null&&locked)npc.releaseTrader(p.getUUID());super.removed(p);}
    @Override public boolean clickMenuButton(Player p,int id){
        if(!(p instanceof ServerPlayer s)||s.containerMenu!=this||!stillValid(p)||npc==null)return false;
        if(id==0){String result=Mercenaries.hire(s,npc);status=switch(result){case "hired"->1;case "funds"->2;case "full"->3;default->4;};broadcastChanges();return status==1;}
        if(!p.getUUID().equals(npc.employer()))return false;
        if(id==1||id==2){npc.commandMode(id-1);status=5;broadcastChanges();return true;}
        if(id==3){
            if(!Mercenaries.dismiss(npc)){status=6;broadcastChanges();return false;}
            s.closeContainer();
            return true;
        }
        return false;
    }
    @Override public void clicked(int slot, int button, ContainerInput input, Player p) {
        if (state()!=1 || !stillValid(p)) return;
        if (input!=ContainerInput.PICKUP && input!=ContainerInput.THROW) return;
        if (slot>=0 && slot<slots.size() && !slots.get(slot).isActive()) return;
        super.clicked(slot, button, input, p);
        if (npc!=null) MercenaryEquipment.update(npc);
    }
    @Override public ItemStack quickMoveStack(Player p,int index) { return ItemStack.EMPTY; }
}
