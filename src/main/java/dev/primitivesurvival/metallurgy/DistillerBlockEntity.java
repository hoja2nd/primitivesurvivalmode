package dev.primitivesurvival.metallurgy;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

/** Slot zero accepts empty glass bottles only; slot one is extraction-only for both metals. */
public final class DistillerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int BOTTLE=0,OUTPUT=1;
    private NonNullList<ItemStack> items=NonNullList.withSize(2,ItemStack.EMPTY);
    public DistillationView view=DistillationView.EMPTY;
    public long receivedAt;
    private int sentStamp=Integer.MIN_VALUE;
    public DistillerBlockEntity(BlockPos pos,BlockState state){super(Distiller.TYPE,pos,state);}
    @Override protected Component getDefaultName(){return Component.translatable("block.primitive_survival.metal_distiller");}
    @Override protected AbstractContainerMenu createMenu(int id,Inventory inventory){return new DistillerMenu(id,inventory,this);}
    @Override public int getContainerSize(){return 2;}
    @Override protected NonNullList<ItemStack> getItems(){return items;}
    @Override protected void setItems(NonNullList<ItemStack> value){items=value;}
    @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);ContainerHelper.saveAllItems(out,items);view.save(out);}
    @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);items=NonNullList.withSize(2,ItemStack.EMPTY);ContainerHelper.loadAllItems(in,items);view=DistillationView.load(in);receivedAt=level==null?0:level.getGameTime();}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    public static void tick(net.minecraft.world.level.Level level,BlockPos pos,BlockState state,DistillerBlockEntity be){
        boolean glass=be.getItem(BOTTLE).is(Items.GLASS_BOTTLE),full=be.getItem(OUTPUT).is(Minerals.MERCURY_BOTTLE);int progress=0,duration=1,rate=1;boolean running=false;
        if(level.getBlockEntity(pos.below()) instanceof FacilityBlockEntity hearth){
            var row=dev.primitivesurvival.crafting.RecipeCatalog.all().get(hearth.selected);
            if(row!=null&&row.has("distillation")&&row.get("distillation").getAsString().equals("mercury")){
                duration=hearth.duration();progress=hearth.progress;rate=dev.primitivesurvival.crafting.ToolFunctions.of(hearth.getItem(FacilityBlockEntity.BELLOWS)).contains("bellows")?2:1;
                running=glass&&hearth.burn>0&&progress>0;
            }
        }
        be.view=new DistillationView(glass||full,glass?progress:full?duration:0,duration,DistillationView.MERCURY,running,rate);
        DistillationView.bottleState(level,pos,be.view.bottle());
        if(be.sentStamp!=be.view.stamp()){be.sentStamp=be.view.stamp();level.sendBlockUpdated(pos,be.getBlockState(),be.getBlockState(),2);}
    }
    @Override public boolean canPlaceItem(int slot,ItemStack stack){return slot==BOTTLE&&stack.is(Items.GLASS_BOTTLE);}
    @Override public int[] getSlotsForFace(Direction face){return face==Direction.DOWN?new int[]{OUTPUT}:new int[]{BOTTLE};}
    @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,Direction face){return canPlaceItem(slot,stack);}
    @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,Direction face){return slot==OUTPUT;}
}
