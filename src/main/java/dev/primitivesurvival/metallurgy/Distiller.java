package dev.primitivesurvival.metallurgy;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.util.RandomSource;

/** A copper retort with an open spout, heated only by the large hearth immediately below. */
public final class Distiller {
    public static Retort BLOCK;
    public static BlockEntityType<DistillerBlockEntity> TYPE;
    public static void initialize(){
        var id=Identifier.parse("primitive_survival:metal_distiller");
        BLOCK=Registry.register(BuiltInRegistries.BLOCK,id,new Retort(BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA)
            .setId(ResourceKey.create(Registries.BLOCK,id)).strength(2).noOcclusion()));
        Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id,FabricBlockEntityTypeBuilder.create(DistillerBlockEntity::new,BLOCK).build());
    }
    public static boolean supported(LevelReader level,BlockPos pos){return level.getBlockState(pos.below()).is(Facilities.BLOCKS[Facilities.LARGE]);}
    public static final class Retort extends BaseEntityBlock {
        private static final VoxelShape SHAPE=Shapes.or(Block.box(1,0,2,10,12,14),Block.box(4,12,6,7,16,10),Block.box(7,10,7,14.5,14,9.5));
        Retort(BlockBehaviour.Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(DistillationView.BOTTLE,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.HORIZONTAL_FACING,DistillationView.BOTTLE);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new DistillerBlockEntity(pos,state);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext context){return supported(context.getLevel(),context.getClickedPos())?defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,context.getHorizontalDirection().getOpposite()):null;}
        @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){return supported(level,pos);}
        @Override protected BlockState updateShape(BlockState state,LevelReader level,ScheduledTickAccess ticks,BlockPos pos,Direction direction,BlockPos neighborPos,BlockState neighbor,RandomSource random){
            return direction==Direction.DOWN&&!canSurvive(state,level,pos)?Blocks.AIR.defaultBlockState():super.updateShape(state,level,ticks,pos,direction,neighborPos,neighbor,random);
        }
        @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return DistillationView.rotate(state.getValue(DistillationView.BOTTLE)?Shapes.or(SHAPE,Block.box(11.5,0,6,15.5,7.5,10)):SHAPE,state.getValue(BlockStateProperties.HORIZONTAL_FACING));}
        @Override protected VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getShape(state,level,pos,context);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState state,BlockEntityType<T> type){return world.isClientSide()?null:createTickerHelper(type,TYPE,DistillerBlockEntity::tick);}
        @Override public void animateTick(BlockState state,Level world,BlockPos pos,RandomSource random){DistillationView.smoke(world,pos,state);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){
            if(!world.isClientSide()&&world.getBlockEntity(pos) instanceof DistillerBlockEntity be)player.openMenu(be);
            return InteractionResult.SUCCESS;
        }
    }
}
