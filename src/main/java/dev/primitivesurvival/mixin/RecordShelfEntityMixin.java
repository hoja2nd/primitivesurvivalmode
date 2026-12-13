package dev.primitivesurvival.mixin;
import dev.primitivesurvival.records.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(ChiseledBookShelfBlockEntity.class)
public abstract class RecordShelfEntityMixin extends BlockEntity implements RecordShelves.Display {
    @Unique private volatile int primitive$display;
    protected RecordShelfEntityMixin(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    @Unique private boolean primitive$record(){return getBlockState().getBlock() instanceof RecordShelves.Shelf;}
    @Override public int primitive$tabletDisplay(){return level!=null&&!level.isClientSide()?RecordShelves.display((ChiseledBookShelfBlockEntity)(Object)this):primitive$display;}
    @Inject(method="acceptsItemType",at=@At("HEAD"),cancellable=true)
    private void primitive$accept(ItemStack stack,CallbackInfoReturnable<Boolean> ci){if(primitive$record())ci.setReturnValue(level!=null&&ClayTablets.locked(stack,level));}
    @Inject(method="updateState",at=@At("TAIL"))
    private void primitive$changed(int slot,CallbackInfo ci){if(primitive$record()&&level!=null){setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}}
    @Inject(method="loadAdditional",at=@At("TAIL"))
    private void primitive$readDisplay(ValueInput input,CallbackInfo ci){
        if(!primitive$record())return;
        int display=input.getIntOr("PrimitiveTabletDisplay",0);
        if(display==primitive$display)return;
        primitive$display=display;
        if(level!=null&&level.isClientSide()){
            var state=getBlockState();
            level.sendBlockUpdated(worldPosition,state,state,Block.UPDATE_CLIENTS);
        }
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return primitive$record()?ClientboundBlockEntityDataPacket.create(this):null;}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){if(!primitive$record())return super.getUpdateTag(registries);var tag=new CompoundTag();tag.putInt("PrimitiveTabletDisplay",primitive$tabletDisplay());return tag;}
}
