package dev.primitivesurvival.tribes;

import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.shapes.*;

public final class CampStandard {
    public static final IntegerProperty CULTURE=IntegerProperty.create("culture",0,5);
    public static Block BLOCK;
    public static BlockEntityType<Marker> TYPE;
    public static void initialize(){
        var id=Identifier.parse("primitive_survival:camp_standard");
        BLOCK=Registry.register(BuiltInRegistries.BLOCK,id,new Standard(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).setId(ResourceKey.create(Registries.BLOCK,id)).strength(1.5F).noOcclusion()));
        Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id,FabricBlockEntityTypeBuilder.create(Marker::new,BLOCK).build());
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be,world)->{if(be instanceof Marker m&&m.id!=null){CampLedger.get(world).generated(m.id,world,m.getBlockPos(),m.culture,m.sites);CampLife.loaded(world,m);}});
    }
    public static final class Standard extends BaseEntityBlock {
        Standard(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(CULTURE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(CULTURE);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Marker(p,s);}
        @Override protected ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level,BlockPos pos,BlockState state,boolean includeData){return ItemStack.EMPTY;}
        @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
        @Override protected VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,BlockPos p,CollisionContext c){return Shapes.empty();}
    }
    public static final class Marker extends BlockEntity {
        public UUID id;public String culture="woodland";
        public CampSites sites=CampSites.EMPTY;
        Marker(BlockPos p,BlockState s){super(TYPE,p,s);}
        public void configure(UUID id,String culture){this.id=id;this.culture=culture;setChanged();}
        public void configure(UUID id,String culture,CampSites sites){configure(id,culture);this.sites=sites;setChanged();}
        @Override protected void saveAdditional(ValueOutput o){super.saveAdditional(o);if(id!=null)o.putString("CampId",id.toString());o.putString("Culture",culture);o.store("Sites",CampSites.CODEC,sites);}
        @Override protected void loadAdditional(ValueInput i){super.loadAdditional(i);try{String s=i.getStringOr("CampId","");id=s.isEmpty()?null:UUID.fromString(s);}catch(IllegalArgumentException e){id=null;}culture=TribeData.CULTURES.contains(i.getStringOr("Culture","woodland"))?i.getStringOr("Culture","woodland"):"woodland";sites=i.read("Sites",CampSites.CODEC).orElse(CampSites.EMPTY);}
        @Override public void setRemoved(){
            if(level instanceof ServerLevel w)CampLife.unloaded(w,this);
            if(level instanceof ServerLevel w&&id!=null){
                // setRemoved also runs during chunk unload. Never request that unloading chunk again.
                var loaded=w.getChunkSource().getChunkNow(worldPosition.getX()>>4,worldPosition.getZ()>>4);
                if(loaded!=null&&!loaded.getBlockState(worldPosition).is(BLOCK)&&CampLedger.get(w).inDimension(id,w))CampLedger.get(w).destroy(id);
            }super.setRemoved();
        }
    }
}
