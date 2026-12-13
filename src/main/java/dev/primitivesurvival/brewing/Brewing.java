package dev.primitivesurvival.brewing;

import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import dev.primitivesurvival.metallurgy.DistillationView;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class Brewing {
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty MOUNTED=net.minecraft.world.level.block.state.properties.BooleanProperty.create("mounted");
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LIQUOR=net.minecraft.world.level.block.state.properties.IntegerProperty.create("liquor",0,2);
    public static Vessel VAT,STILL;
    public static BlockEntityType<BrewingBlockEntity> TYPE;
    public static void initialize(){
        BrewingEffects.initialize();BrewingItems.initialize();DelayedDamage.initialize();BrewingData.initialize();HerbPlants.initialize();PotBrews.initialize();LiquorParticles.initialize();
        VAT=add("fermentation_vat",false);STILL=add("copper_still",true);
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Identifier.parse("primitive_survival:brewing_vessel"),
            FabricBlockEntityTypeBuilder.create(BrewingBlockEntity::new,VAT,STILL).build());
    }
    private static Vessel add(String name,boolean still){
        var id=Identifier.parse("primitive_survival:"+name);
        var block=Registry.register(BuiltInRegistries.BLOCK,id,new Vessel(still,BlockBehaviour.Properties.ofFullCopy(still?Blocks.IRON_BLOCK:Blocks.TERRACOTTA)
            .setId(ResourceKey.create(Registries.BLOCK,id)).strength(still?2:1.5F).noOcclusion()));
        Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(block,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));return block;
    }
    public static boolean heated(Level world,BlockPos at){
        if(world.getBlockEntity(at.below()) instanceof FacilityBlockEntity hearth)return hearth.burn>0;
        var below=world.getBlockState(at.below());
        return below.is(Blocks.FIRE)||below.is(Blocks.SOUL_FIRE)||below.getValueOrElse(BlockStateProperties.LIT,false)&&
            (below.getBlock() instanceof CampfireBlock||below.getBlock() instanceof AbstractFurnaceBlock);
    }
    public static boolean smallSupport(LevelReader world,BlockPos at){return world.getBlockState(at.below()).is(dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.SMALL]);}
    public static boolean smallHeated(Level world,BlockPos at){return smallSupport(world,at)&&world.getBlockEntity(at.below()) instanceof FacilityBlockEntity be&&be.burn>0;}
    public static final class Vessel extends BaseEntityBlock {
        public final boolean still;
        Vessel(boolean still,BlockBehaviour.Properties props){super(props);this.still=still;registerDefaultState(stateDefinition.any().setValue(MOUNTED,false).setValue(LIQUOR,0).setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(DistillationView.BOTTLE,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(MOUNTED,LIQUOR,BlockStateProperties.HORIZONTAL_FACING,DistillationView.BOTTLE);}
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return !still?defaultBlockState():smallSupport(c.getLevel(),c.getClickedPos())?defaultBlockState().setValue(MOUNTED,true).setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite()):null;}
        @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(BlockStateProperties.HORIZONTAL_FACING,r.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos p,Direction d,BlockPos neighbor,BlockState n,net.minecraft.util.RandomSource r){return still&&s.getValue(MOUNTED)&&d==Direction.DOWN&&!smallSupport(w,p)?Blocks.AIR.defaultBlockState():super.updateShape(s,w,ticks,p,d,neighbor,n,r);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new BrewingBlockEntity(pos,state);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return still?
            DistillationView.rotate(Shapes.or(Block.box(1,0,2,10,12,14),Block.box(4,12,6,7,16,10),Block.box(7,10,7,14.5,14,9.5),s.getValue(DistillationView.BOTTLE)?Block.box(11.5,0,6,15.5,7.5,10):Shapes.empty()),s.getValue(BlockStateProperties.HORIZONTAL_FACING)):
            Block.box(1,0,1,15,14,15);}
        @Override public void animateTick(BlockState s,Level w,BlockPos p,net.minecraft.util.RandomSource r){if(still)DistillationView.smoke(w,p,s);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){
            if(!world.isClientSide()&&world.getBlockEntity(pos) instanceof BrewingBlockEntity be)player.openMenu(be);return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useItemOn(ItemStack s,BlockState state,Level w,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
            if(still&&PotBrews.pot(s)){
                if(!w.isClientSide()&&w.getBlockEntity(pos) instanceof BrewingBlockEntity be&&be.pour(s)){p.setItemInHand(hand,new ItemStack(dev.primitivesurvival.ModItems.FIRED_POT));return InteractionResult.SUCCESS;}
                if(w.isClientSide())return InteractionResult.SUCCESS;
            }return super.useItemOn(s,state,w,pos,p,hand,hit);
        }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState state,BlockEntityType<T> type){
            return world.isClientSide()?null:createTickerHelper(type,TYPE,BrewingBlockEntity::tick);
        }
    }
}
