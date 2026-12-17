package dev.primitivesurvival.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PebbleBlock extends SurfaceCoverBlock {
    static final VoxelShape PEBBLE_SHAPE = Block.box(4, 0, 5, 12, 3, 11);
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty ROTATION=net.minecraft.world.level.block.state.properties.IntegerProperty.create("rotation",0,7);
    private final Item pebble;
    private final int count;
    private final VoxelShape[] shapes=new VoxelShape[8];
    public PebbleBlock(Item pebble, BlockBehaviour.Properties properties) { this(pebble, 1, PEBBLE_SHAPE, properties); }
    public PebbleBlock(Item item, int count, VoxelShape shape, BlockBehaviour.Properties properties) {
        super(properties); this.pebble = item; this.count = count;
        registerDefaultState(stateDefinition.any().setValue(ROTATION,0).setValue(FLAME,0));
        for(int n=0;n<8;n++){
            double angle=Math.toRadians(n*45),cos=Math.cos(angle),sin=Math.sin(angle);
            var rotated=net.minecraft.world.phys.shapes.Shapes.empty();
            for(var box:shape.toAabbs()){
                double minX=Double.POSITIVE_INFINITY,minZ=minX,maxX=Double.NEGATIVE_INFINITY,maxZ=maxX;
                for(double x:new double[]{box.minX,box.maxX})for(double z:new double[]{box.minZ,box.maxZ}){
                    double rx=.5+(x-.5)*cos-(z-.5)*sin,rz=.5+(x-.5)*sin+(z-.5)*cos;
                    minX=Math.min(minX,rx);maxX=Math.max(maxX,rx);minZ=Math.min(minZ,rz);maxZ=Math.max(maxZ,rz);
                }
                rotated=net.minecraft.world.phys.shapes.Shapes.or(rotated,net.minecraft.world.phys.shapes.Shapes.box(minX,box.minY,minZ,maxX,box.maxY,maxZ));
            }
            shapes[n]=rotated;
        }
    }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder){builder.add(ROTATION,FLAME);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context){return defaultBlockState().setValue(ROTATION,context.getLevel().getRandom().nextInt(8));}
    @Override protected BlockState rotate(BlockState state,net.minecraft.world.level.block.Rotation rotation){return state.setValue(ROTATION,(state.getValue(ROTATION)+rotation.ordinal()*2)%8);}
    @Override protected BlockState mirror(BlockState state,net.minecraft.world.level.block.Mirror mirror){int n=state.getValue(ROTATION);return state.setValue(ROTATION,Math.floorMod(switch(mirror){case NONE->n;case LEFT_RIGHT->-n;case FRONT_BACK->4-n;},8));}
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(ROTATION)];
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        var ground = world.getBlockState(pos.below());
        boolean natural = ground.is(net.minecraft.tags.BlockTags.DIRT) || ground.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) ||
            ground.is(net.minecraft.world.level.block.Blocks.PODZOL) || ground.is(net.minecraft.world.level.block.Blocks.MYCELIUM) ||
            ground.is(net.minecraft.tags.BlockTags.SAND) ||
            (pebble != dev.primitivesurvival.ModItems.PLANT_FIBER &&
                (Geology.host(ground) || ground.is(net.minecraft.world.level.block.Blocks.GRAVEL)));
        return natural && ground.isFaceSturdy(world, pos.below(), Direction.UP);
    }
    @Override protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (!state.canSurvive(world, pos)) world.destroyBlock(pos, true);
    }
    @Override protected BlockState updateShape(BlockState state,LevelReader world,net.minecraft.world.level.ScheduledTickAccess ticks,BlockPos pos,Direction direction,BlockPos neighborPos,BlockState neighbor,net.minecraft.util.RandomSource random){
        return direction==Direction.DOWN&&!state.canSurvive(world,pos)?net.minecraft.world.level.block.Blocks.AIR.defaultBlockState():super.updateShape(state,world,ticks,pos,direction,neighborPos,neighbor,random);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }
}
