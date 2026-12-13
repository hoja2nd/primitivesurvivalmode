package dev.primitivesurvival.mixin;
import java.util.*;
import net.minecraft.core.component.*;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Keep the native block/entity/renderer; upgrade its real persistent container to chest capacity. */
@Mixin(DecoratedPotBlockEntity.class)
public abstract class LargePotStorageMixin implements Container {
    @Shadow private ItemStack item;
    @Unique private SimpleContainer primitive$storage;
    @Unique private SimpleContainer primitive$contents(){
        if(primitive$storage==null){primitive$storage=new SimpleContainer(27);if(!item.isEmpty())primitive$storage.setItem(0,item);item=ItemStack.EMPTY;}
        return primitive$storage;
    }
    @Unique private void primitive$unpack(){primitive$contents();((RandomizableContainer)(Object)this).unpackLootTable(null);}
    @Override public int getContainerSize(){return 27;}
    @Override public boolean isEmpty(){primitive$unpack();return primitive$contents().isEmpty();}
    @Override public ItemStack getItem(int slot){primitive$unpack();return primitive$contents().getItem(slot);}
    @Override public ItemStack removeItem(int slot,int count){primitive$unpack();var result=primitive$contents().removeItem(slot,count);setChanged();return result;}
    @Override public ItemStack removeItemNoUpdate(int slot){primitive$unpack();return primitive$contents().removeItemNoUpdate(slot);}
    @Override public void setItem(int slot,ItemStack stack){primitive$unpack();primitive$contents().setItem(slot,stack);setChanged();}
    @Override public void clearContent(){((RandomizableContainer)(Object)this).setLootTable(null);primitive$contents().clearContent();setChanged();}
    @Inject(method="getTheItem",at=@At("HEAD"),cancellable=true)
    private void primitive$firstSlot(CallbackInfoReturnable<ItemStack> ci){ci.setReturnValue(getItem(0));}
    @Inject(method="splitTheItem",at=@At("HEAD"),cancellable=true)
    private void primitive$splitFirst(int count,CallbackInfoReturnable<ItemStack> ci){ci.setReturnValue(removeItem(0,count));}
    @Inject(method="setTheItem",at=@At("HEAD"),cancellable=true)
    private void primitive$setFirst(ItemStack stack,CallbackInfo ci){setItem(0,stack);ci.cancel();}
    @Inject(method="saveAdditional",at=@At("TAIL"))
    private void primitive$save(ValueOutput out,CallbackInfo ci){var c=primitive$contents();out.discard("item");out.store("PrimitiveLargePot",ItemStack.OPTIONAL_CODEC.listOf(),java.util.stream.IntStream.range(0,27).mapToObj(c::getItem).toList());}
    @Inject(method="loadAdditional",at=@At("TAIL"))
    private void primitive$load(ValueInput in,CallbackInfo ci){primitive$storage=null;var saved=in.read("PrimitiveLargePot",ItemStack.OPTIONAL_CODEC.listOf());if(saved.isPresent()){item=ItemStack.EMPTY;var c=primitive$contents();var stacks=saved.get();for(int i=0;i<Math.min(27,stacks.size());i++)c.setItem(i,stacks.get(i));}}
    @Inject(method="collectImplicitComponents",at=@At("TAIL"))
    private void primitive$components(DataComponentMap.Builder out,CallbackInfo ci){var c=primitive$contents();out.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(java.util.stream.IntStream.range(0,27).mapToObj(c::getItem).toList()));}
    @Inject(method="applyImplicitComponents",at=@At("TAIL"))
    private void primitive$apply(DataComponentGetter in,CallbackInfo ci){item=ItemStack.EMPTY;primitive$storage=null;var c=primitive$contents();in.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).copyInto(c.items);}
    @Inject(method="removeComponentsFromTag",at=@At("TAIL"))
    private void primitive$removeTag(ValueOutput out,CallbackInfo ci){out.discard("PrimitiveLargePot");}
}
