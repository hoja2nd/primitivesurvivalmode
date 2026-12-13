package dev.primitivesurvival.mixin;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.mounts.Mounts;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractMountInventoryMenu.class)
public abstract class MountMenuTransferMixin extends AbstractContainerMenu {
    @Shadow @Final protected LivingEntity mount;
    @Shadow @Final protected Container mountContainer;
    protected MountMenuTransferMixin(MenuType<?> t,int i){super(t,i);}
    @Inject(method="quickMoveStack",at=@At("HEAD"),cancellable=true)
    private void primitive$reinsTransfer(Player p,int index,CallbackInfoReturnable<ItemStack> ci){
        if(!((Object)this instanceof HorseInventoryMenu)||!Mounts.supports(mount)||index<0||index>=slots.size())return;
        int reins=1,start=2+mountContainer.getContainerSize();var slot=slots.get(index);var s=slot.getItem();
        if(index!=reins&&!(index>=start&&s.is(ModItems.ROPE)&&!slots.get(reins).hasItem()))return;
        if(!slots.get(reins).isActive()||s.isEmpty()){ci.setReturnValue(ItemStack.EMPTY);return;}
        var before=s.copy();boolean moved=index==reins?moveItemStackTo(s,start,start+36,false):moveItemStackTo(s,reins,reins+1,false);
        if(moved){if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,s);}ci.setReturnValue(moved?before:ItemStack.EMPTY);
    }
}
