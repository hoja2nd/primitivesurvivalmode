package dev.primitivesurvival.mixin;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.mounts.*;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HorseInventoryMenu.class)
public abstract class MountMenuMixin extends AbstractContainerMenu {
    protected MountMenuMixin(MenuType<?> type,int id){super(type,id);}
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$reins(int id,Inventory inventory,Container contents,AbstractHorse horse,int columns,CallbackInfo ci){
        if(!Mounts.supports(horse))return;
        for(int i=2;i<2+contents.getContainerSize();i++){
            var old=slots.get(i);var bag=new Slot(contents,i-2,old.x,old.y){@Override public boolean mayPlace(ItemStack s){return horse.isSaddled();}};
            bag.index=i;slots.set(i,bag);
        }
        // Retire the body-armor slot without stranding an old save's equipment.
        if(!inventory.player.level().isClientSide()&&!horse.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.BODY).isEmpty()){
            var armor=horse.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.BODY).copy();
            horse.setItemSlot(net.minecraft.world.entity.EquipmentSlot.BODY,ItemStack.EMPTY);
            inventory.add(armor);if(!armor.isEmpty())inventory.player.drop(armor,false,net.minecraft.util.Prediction.SERVER_ONLY);
        }
        var storage=inventory.player.level().isClientSide()?new net.minecraft.world.SimpleContainer(1):Mounts.state(horse).reins;
        var reins=new Slot(storage,0,8,36){
            @Override public boolean mayPlace(ItemStack stack){return horse.isTamed()&&stack.is(ModItems.ROPE);}
            @Override public boolean isActive(){return horse.isTamed();}
            @Override public int getMaxStackSize(){return 1;}
        };reins.index=1;slots.set(1,reins);
    }
}
