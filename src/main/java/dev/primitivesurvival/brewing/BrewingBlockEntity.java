package dev.primitivesurvival.brewing;

import com.google.gson.JsonObject;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import dev.primitivesurvival.metallurgy.DistillationView;

/** Nine native-size recipe cells, sealed product and recovered empty containers. No simulated fluid. */
public final class BrewingBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int OUTPUT=9,REMAINDER=10,GLASS=11,SIZE=12;
    private NonNullList<ItemStack> items=NonNullList.withSize(SIZE,ItemStack.EMPTY);
    public int progress,duration,status;
    public String selected="",active="",signature="";
    public String liquor="";public int liquorUnits,distillProgress;
    public DistillationView view=DistillationView.EMPTY;
    public long receivedAt;
    private int sentStamp=Integer.MIN_VALUE;
    private void syncView(){
        if(level==null||!still())return;
        boolean glass=getItem(GLASS).is(Items.GLASS_BOTTLE),full=getItem(OUTPUT).is(BrewingItems.SPIRIT);
        view=new DistillationView(glass||full,glass?distillProgress:full?distillTicks():0,distillTicks(),DistillationView.SPIRIT,status==1&&glass&&liquorUnits>0,1);
        DistillationView.bottleState(level,worldPosition,view.bottle());
        if(sentStamp!=view.stamp()){sentStamp=view.stamp();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    public final ContainerData tankData=new ContainerData(){
        public int get(int i){return switch(i){case 0->distillProgress;case 1->distillTicks();case 2->liquorUnits;case 3->liquorKind();case 4->status;default->0;};}
        public void set(int i,int v){}public int getCount(){return 5;}
    };
    public int distillTicks(){return BrewingData.data().getAsJsonObject("pot_brewing").get("distill_ticks").getAsInt();}
    public boolean legacyInputs(){for(int i=0;i<9;i++)if(!getItem(i).isEmpty())return true;return !getItem(10).isEmpty();}
    public boolean pour(ItemStack pot){
        if(level==null||level.isClientSide()||!still()||!Brewing.smallSupport(level,worldPosition)||liquorUnits!=0||legacyInputs()||pot.getCount()!=1)return false;
        PotBrews.tick(pot,level);if(!PotBrews.alcohol(pot))return false;
        liquor=PotBrews.content(pot).stage();liquorUnits=BrewingData.data().getAsJsonObject("pot_brewing").get("bottles_per_pot").getAsInt();distillProgress=0;syncLiquid();setChanged();return true;
    }
    private void syncLiquid(){if(level!=null&&still()){int kind=liquorUnits==0?0:liquor.equals("beer")?1:2;var state=getBlockState();if(state.getValue(Brewing.LIQUOR)!=kind)level.setBlock(worldPosition,state.setValue(Brewing.LIQUOR,kind),3);}}
    private int liquorKind(){return switch(liquor){case "beer"->1;case "mead"->2;case PotBrews.CANE_WINE->3;default->0;};}
    public int liquidColor(){return liquidColor(liquorKind());}
    public static int liquidColor(int kind){return switch(kind){case 2->0xFFD6AF52;case 3->0xFFB67B4D;default->0xFFB17D33;};}
    private void distill(){
        syncLiquid();if(liquorUnits<=0){status=0;return;}
        if(!Brewing.smallHeated(level,worldPosition)){status=2;return;}
        if(!getItem(GLASS).is(Items.GLASS_BOTTLE)||!fits(OUTPUT,new ItemStack(BrewingItems.SPIRIT))){status=3;return;}
        status=1;distillProgress++;setChanged();if(distillProgress<distillTicks())return;
        getItem(GLASS).shrink(1);insert(OUTPUT,new ItemStack(BrewingItems.SPIRIT));liquorUnits--;distillProgress=0;if(liquorUnits==0)liquor="";syncLiquid();setChanged();
    }
    public final ContainerData data=new ContainerData(){
        public int get(int i){return switch(i){case 0->still()?1:0;case 1->progress;case 2->duration;case 3->status;default->0;};}
        public void set(int i,int value){}public int getCount(){return 4;}
    };
    public BrewingBlockEntity(BlockPos pos,BlockState state){super(Brewing.TYPE,pos,state);}
    public boolean still(){return ((Brewing.Vessel)getBlockState().getBlock()).still;}
    public String station(){return still()?"copper_still":"fermentation_vat";}
    public boolean supports(JsonObject row){return row.get("station").getAsString().equals(station())||row.has("legacy_station")&&row.get("legacy_station").getAsString().equals(station());}
    private Map.Entry<String,JsonObject> matching(){
        return RecipeCatalog.all().entrySet().stream().filter(e->supports(e.getValue())).sorted(Map.Entry.comparingByKey())
            .filter(e->RecipeLayout.forGrid(e.getValue(),RecipeCatalog.resolve(e.getKey(),e.getValue(),true),this)!=null).findFirst().orElse(null);
    }
    private boolean fits(int slot,ItemStack result){
        var existing=getItem(slot);return result.isEmpty()||existing.isEmpty()||ItemStack.isSameItemSameComponents(existing,result)&&existing.getCount()+result.getCount()<=existing.getMaxStackSize();
    }
    private void insert(int slot,ItemStack result){if(result.isEmpty())return;if(getItem(slot).isEmpty())setItem(slot,result);else getItem(slot).grow(result.getCount());}
    public static void tick(net.minecraft.world.level.Level world,BlockPos pos,BlockState state,BrewingBlockEntity be){
        if(!(world instanceof ServerLevel))return;
        if(be.still()&&!be.legacyInputs()){be.distill();be.syncView();return;}
        var match=be.matching();
        if(match==null){if(be.progress!=0||be.duration!=0||!be.active.isEmpty()){be.progress=0;be.duration=0;be.active="";be.signature="";be.setChanged();}be.status=0;return;}
        var row=match.getValue();var identity=row.deepCopy();identity.remove("legacy");String signature=identity.toString();
        if(identity.has("legacy_station")){identity.addProperty("station",identity.remove("legacy_station").getAsString());signature=identity.toString();}
        if(!be.active.equals(match.getKey())||!be.signature.equals(signature)){be.progress=0;be.active=match.getKey();be.signature=signature;be.setChanged();}
        be.selected=match.getKey();be.duration=row.get("duration").getAsInt();
        if(be.duration<1||be.duration>30000)throw new IllegalArgumentException("Brewing duration must fit menu data");
        if(row.has("heat")&&row.get("heat").getAsBoolean()&&!Brewing.heated(world,pos)){be.status=2;return;}
        ItemStack output=RecipeCatalog.output(row,be),remainder=ItemStack.EMPTY;
        if(row.has("remainder")){var r=row.getAsJsonObject("remainder");remainder=new ItemStack(RecipeCatalog.item(r.get("item").getAsString()),r.get("count").getAsInt());}
        if(!be.fits(OUTPUT,output)||!be.fits(REMAINDER,remainder)){be.status=3;return;}
        be.status=1;be.progress++;be.setChanged();
        if(be.progress<be.duration)return;
        var recipe=RecipeCatalog.resolve(match.getKey(),row,true);
        // The same server tick validates all inputs/output space and commits the whole batch once.
        for(var cell:RecipeLayout.cells(row,0,recipe.materials()))be.getItem(cell.slot()).shrink(cell.count());
        be.insert(OUTPUT,output);be.insert(REMAINDER,remainder);be.progress=0;be.active="";be.signature="";be.setChanged();
    }
    @Override protected Component getDefaultName(){return Component.translatable("block.primitive_survival."+station());}
    @Override protected AbstractContainerMenu createMenu(int id,Inventory inv){return still()&&!legacyInputs()?new CopperStillMenu(id,inv,this):new BrewingMenu(id,inv,this,data);}
    @Override public int getContainerSize(){return SIZE;}
    @Override protected NonNullList<ItemStack> getItems(){return items;}
    @Override protected void setItems(NonNullList<ItemStack> items){this.items=items;}
    @Override public boolean canPlaceItem(int slot,ItemStack stack){return still()?slot==GLASS&&stack.is(Items.GLASS_BOTTLE):slot>=0&&slot<9;}
    @Override public int[] getSlotsForFace(Direction d){return d==Direction.DOWN?new int[]{OUTPUT,REMAINDER}:still()?new int[]{GLASS}:new int[]{0,1,2,3,4,5,6,7,8};}
    @Override public boolean canPlaceItemThroughFace(int i,ItemStack s,Direction d){return canPlaceItem(i,s);}
    @Override public boolean canTakeItemThroughFace(int i,ItemStack s,Direction d){return i==OUTPUT||i==REMAINDER;}
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);ContainerHelper.saveAllItems(out,items);out.putInt("Progress",progress);out.putString("Active",active);out.putString("Signature",signature);out.putString("Selected",selected);
        out.putString("Liquor",liquor);out.putInt("LiquorUnits",liquorUnits);out.putInt("DistillProgress",distillProgress);
        view.save(out);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);items=NonNullList.withSize(SIZE,ItemStack.EMPTY);ContainerHelper.loadAllItems(in,items);
        progress=Math.max(0,in.getIntOr("Progress",0));active=in.getStringOr("Active","");signature=in.getStringOr("Signature","");selected=in.getStringOr("Selected","");
        liquor=in.getStringOr("Liquor","");liquorUnits=Math.max(0,in.getIntOr("LiquorUnits",0));distillProgress=Math.max(0,in.getIntOr("DistillProgress",0));
        view=DistillationView.load(in);receivedAt=level==null?0:level.getGameTime();
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){
        if(level instanceof ServerLevel world&&liquorUnits>0){
            world.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(LiquorParticles.SPLASH,liquidColor()),pos.getX()+.5,pos.getY()+.65,pos.getZ()+.5,28,.3,.18,.3,.17);
            world.playSound(null,pos,net.minecraft.sounds.SoundEvents.GENERIC_SPLASH,net.minecraft.sounds.SoundSource.BLOCKS,1,1);
            liquor="";liquorUnits=0;distillProgress=0;
        }super.preRemoveSideEffects(pos,state);
    }
}
