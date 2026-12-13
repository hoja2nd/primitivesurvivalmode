package dev.primitivesurvival.painting;

import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.ModMenus;
import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.*;

/** Item and placed box both use the native container component; only finished paints are admitted. */
public final class PaintBoxes {
    public static final int SIZE=9;
    public record Preview(List<ItemStack> paints) implements net.minecraft.world.inventory.tooltip.TooltipComponent {
        public Preview { paints=paints.stream().map(ItemStack::copy).toList(); }
    }
    public static Item UNFIRED;public static Box BLOCK;public static Item ITEM;public static BlockEntityType<Entity> TYPE;
    public static Identifier id(String name){return Identifier.parse("primitive_survival:"+name);}
    public static List<ItemStack> contents(ItemStack box){var out=new ArrayList<ItemStack>();for(var p:box.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList())if(!p.isEmpty())out.add(p.copy());return out;}
    public static void contents(ItemStack box,List<ItemStack> paints){if(paints.size()>SIZE||paints.stream().anyMatch(p->Paints.colour(p)==null||p.getCount()!=1))throw new IllegalArgumentException("Palette accepts nine finished paint portions");box.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(paints));}
    public static boolean insert(List<ItemStack> paints,ItemStack moving){
        var colour=Paints.colour(moving);if(colour==null)return false;
        for(int i=0;i<paints.size();i++){var old=Paints.colour(paints.get(i));if(old!=null&&old.rgb()==colour.rgb()&&old.remaining()+colour.remaining()<=PaintColour.MAX){paints.set(i,Paints.stack(PaintColour.mix(List.of(old,colour))));moving.shrink(1);return true;}}
        if(paints.size()>=SIZE)return false;paints.add(moving.split(1));return true;
    }
    public static List<ItemStack> carried(Player player){var boxes=new ArrayList<ItemStack>();for(int i=0;i<player.getInventory().getContainerSize();i++){var s=player.getInventory().getItem(i);if(s.is(ITEM))boxes.add(s);}if(player instanceof ServerPlayer p)for(var s:dev.primitivesurvival.storage.MaterialPouch.get(p).items)if(s.is(ITEM))boxes.add(s);return boxes;}
    public static boolean spend(Player player,int rgb){return spend(player,rgb,1)==1;}
    public static int spend(Player player,int rgb,int requested){
        int used=0;for(var box:carried(player)){var paints=contents(box);boolean changed=false;for(int i=0;i<paints.size()&&used<requested;){var colour=Paints.colour(paints.get(i));if(colour==null||colour.rgb()!=rgb){i++;continue;}int n=Math.min(requested-used,colour.remaining());used+=n;changed=true;if(n==colour.remaining())paints.remove(i);else{Paints.set(paints.get(i),colour.withRemaining(colour.remaining()-n));i++;}}
            if(changed)contents(box,paints);if(used==requested)break;
        }if(used>0){player.getInventory().setChanged();if(player instanceof ServerPlayer p)dev.primitivesurvival.storage.MaterialPouch.get(p).setChanged();}return used;
    }
    public static void initialize(){
        var raw=id("unfired_paint_palette");UNFIRED=Registry.register(BuiltInRegistries.ITEM,raw,new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,raw))));
        var id=id("paint_box");BLOCK=Registry.register(BuiltInRegistries.BLOCK,id,new Box(BlockBehaviour.Properties.of().mapColor(Blocks.TERRACOTTA.defaultBlockState().getMapColor(null,BlockPos.ZERO)).strength(.05F).sound(SoundType.DECORATED_POT).noOcclusion().setId(ResourceKey.create(Registries.BLOCK,id))));
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id,FabricBlockEntityTypeBuilder.create(Entity::new,BLOCK).build());
        ITEM=Registry.register(BuiltInRegistries.ITEM,id,new BoxItem(BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1).component(DataComponents.CONTAINER,ItemContainerContents.EMPTY).useBlockDescriptionPrefix()));
    }
    public static final class BoxItem extends BlockItem {
        BoxItem(Block block,Properties p){super(block,p);}
        @Override public boolean canFitInsideContainerItems(){return false;}
        @Override public Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> getTooltipImage(ItemStack stack){
            if(!stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY,net.minecraft.world.item.component.TooltipDisplay.DEFAULT).shows(DataComponents.CONTAINER))return Optional.empty();
            var slots=NonNullList.withSize(SIZE,ItemStack.EMPTY);stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).copyInto(slots);
            return slots.stream().anyMatch(p->Paints.colour(p)!=null)?Optional.of(new Preview(slots)):Optional.empty();
        }
        @Override public boolean overrideOtherStackedOnMe(ItemStack self,ItemStack other,Slot slot,ClickAction action,Player player,SlotAccess cursor){
            if(!slot.allowModification(player)||action!=ClickAction.SECONDARY&&other.isEmpty())return false;
            var paints=contents(self);if(other.isEmpty()){if(!paints.isEmpty())cursor.set(paints.removeLast());}else if(!insert(paints,other))return false;
            contents(self,paints);return true;
        }
        @Override public boolean overrideStackedOnOther(ItemStack self,Slot slot,ClickAction action,Player player){
            if(!slot.allowModification(player)||action!=ClickAction.SECONDARY&&slot.getItem().isEmpty())return false;
            var paints=contents(self);if(slot.getItem().isEmpty()){if(!paints.isEmpty())slot.setByPlayer(paints.removeLast());}else{if(!slot.mayPickup(player)||!insert(paints,slot.getItem()))return false;slot.setChanged();}
            contents(self,paints);return true;
        }
    }
    public static final class Box extends BaseEntityBlock {
        Box(BlockBehaviour.Properties p){super(p);}
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter level,BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){return Block.box(1,0,1,15,2,15);}
        @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Entity(p,s);}
        @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player player,BlockHitResult hit){if(player instanceof ServerPlayer p&&level.getBlockEntity(pos) instanceof Entity box)p.openMenu(box);return InteractionResult.SUCCESS;}
        @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder params){var stack=new ItemStack(ITEM);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Entity box)stack.applyComponents(box.collectComponents());return List.of(stack);}
        @Override public BlockState playerWillDestroy(Level level,BlockPos pos,BlockState s,Player player){if(player.preventsBlockDrops()&&level instanceof ServerLevel server&&level.getBlockEntity(pos) instanceof Entity box&&!box.isEmpty()){var stack=new ItemStack(ITEM);stack.applyComponents(box.collectComponents());popResource(server,pos,stack);}return super.playerWillDestroy(level,pos,s,player);}
    }
    public static final class Entity extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items=NonNullList.withSize(SIZE,ItemStack.EMPTY);
        public Entity(BlockPos p,BlockState s){super(TYPE,p,s);}
        @Override public net.minecraft.nbt.CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
        @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
        @Override public void setChanged(){super.setChanged();if(level instanceof ServerLevel world&&world.getBlockEntity(worldPosition)==this)world.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
        @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){} // Contents travel inside the one dropped palette, as with a native shulker box.
        @Override protected Component getDefaultName(){return Component.translatable("block.primitive_survival.paint_box");}
        @Override protected NonNullList<ItemStack> getItems(){return items;}
        @Override protected void setItems(NonNullList<ItemStack> value){items=value;}
        @Override public int getContainerSize(){return SIZE;}
        @Override public boolean canPlaceItem(int slot,ItemStack s){return Paints.colour(s)!=null;}
        @Override protected AbstractContainerMenu createMenu(int id,Inventory inventory){return new Menu(id,inventory,this);}
        @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);ContainerHelper.saveAllItems(out,items);}
        @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);items=NonNullList.withSize(SIZE,ItemStack.EMPTY);ContainerHelper.loadAllItems(in,items);}
        @Override protected void applyImplicitComponents(DataComponentGetter c){super.applyImplicitComponents(c);c.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).copyInto(items);}
        @Override protected void collectImplicitComponents(DataComponentMap.Builder c){super.collectImplicitComponents(c);c.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(items));}
    }
    public static final class Menu extends AbstractContainerMenu {
        private final Container box;
        public Menu(int id,Inventory inventory){this(id,inventory,new SimpleContainer(SIZE));}
        public Menu(int id,Inventory inventory,Container box){super(ModMenus.PAINT_BOX,id);this.box=box;
            for(int i=0;i<SIZE;i++)addSlot(new Slot(box,i,62+i%3*18,18+i/3*18){@Override public boolean mayPlace(ItemStack s){return Paints.colour(s)!=null;}});
            addStandardInventorySlots(inventory,8,84);
        }
        @Override public boolean stillValid(Player p){return p.isAlive()&&!p.isSpectator()&&box.stillValid(p);}
        @Override public ItemStack quickMoveStack(Player p,int index){if(!stillValid(p)||index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);var moving=slot.getItem();var old=moving.copy();if(moving.isEmpty())return ItemStack.EMPTY;if(index>=SIZE){var paints=new ArrayList<ItemStack>();for(int i=0;i<SIZE;i++)if(!box.getItem(i).isEmpty())paints.add(box.getItem(i).copy());if(!insert(paints,moving))return ItemStack.EMPTY;for(int i=0;i<SIZE;i++)box.setItem(i,i<paints.size()?paints.get(i):ItemStack.EMPTY);box.setChanged();}else if(!moveItemStackTo(moving,SIZE,slots.size(),false))return ItemStack.EMPTY;if(moving.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();return old;}
    }
    private PaintBoxes(){}
}
