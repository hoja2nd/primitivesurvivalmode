package dev.primitivesurvival.world;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Two native block positions, one item, with the original medium branch's3×2 cross-section. */
public final class YewBranchBlock extends SurfaceCoverBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<BedPart> PART=BlockStateProperties.BED_PART;
    public YewBranchBlock(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.SOUTH).setValue(PART,BedPart.FOOT).setValue(FLAME,0));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,PART,FLAME);}
    private BlockPos other(BlockState s,BlockPos p){return p.relative(s.getValue(PART)==BedPart.FOOT?s.getValue(FACING):s.getValue(FACING).getOpposite());}
    private boolean paired(BlockState s,BlockState n){return n.is(this)&&n.getValue(FACING)==s.getValue(FACING)&&n.getValue(PART)!=s.getValue(PART);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return s.getValue(FACING).getAxis()==Direction.Axis.Z?Block.box(6.5,0,0,9.5,2,16):Block.box(0,0,6.5,16,2,9.5);}
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p){return w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);}
    @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,net.minecraft.util.RandomSource r){return d==Direction.DOWN&&!canSurvive(s,w,p)?Blocks.AIR.defaultBlockState():s;}
    @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel w,BlockPos p,boolean moved){
        var next=other(s,p);
        var mate=w.getBlockState(next);
        if(paired(s,mate)){
            if(burning(s)){
                // Both halves can be selected independently. Let a lit mate finish its own tick.
                if(!burning(mate))w.removeBlock(next,false);
            }else if(s.getValue(PART)==BedPart.HEAD)w.destroyBlock(next,true);
            else w.removeBlock(next,false);
        }
        super.affectNeighborsAfterRemoval(s,w,p,moved);
    }
    @Override public BlockState playerWillDestroy(Level w,BlockPos p,BlockState s,Player player){if(!w.isClientSide()&&player.hasInfiniteMaterials()){var next=other(s,p);if(paired(s,w.getBlockState(next)))w.removeBlock(next,false);}return super.playerWillDestroy(w,p,s,player);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos p,Player player,BlockHitResult hit){return InteractionResult.PASS;}
    public static boolean place(WorldGenLevel world, BlockPos foot, Direction facing) {
        var head = foot.relative(facing);
        var state = Yews.BRANCHES.defaultBlockState().setValue(FACING, facing);
        if (!world.ensureCanWrite(foot) || !world.ensureCanWrite(head) || !world.isEmptyBlock(foot) || !world.isEmptyBlock(head)
            || !state.canSurvive(world, foot) || !state.canSurvive(world, head)
            || !SurfaceBranchSpacing.fits(world, foot, state, foot) || !SurfaceBranchSpacing.fits(world, head, state, head)) return false;
        world.setBlock(foot, state.setValue(PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
        world.setBlock(head, state.setValue(PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
        return true;
    }
}
