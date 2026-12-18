package dev.primitivesurvival.fire;

import dev.primitivesurvival.world.TreeFire;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

/** A short-lived film on a vertical surface, including stone where floor fire cannot survive. */
public final class BottleWallFire extends BaseFireBlock {
    public static BottleWallFire BLOCK;
    private static final BooleanProperty SOUL=BooleanProperty.create("soul");
    private static final EnumProperty<Direction> FACE=BlockStateProperties.HORIZONTAL_FACING;

    static void initialize() {
        var id=Identifier.parse("primitive_survival:bottle_wall_fire");
        BLOCK=Registry.register(BuiltInRegistries.BLOCK,id,new BottleWallFire(BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK,id)).noCollision().noOcclusion().noLootTable()
            .replaceable().lightLevel(s->s.getValue(SOUL)?10:15)));
    }
    private BottleWallFire(BlockBehaviour.Properties properties){super(properties,1);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACE,SOUL);}
    @Override protected boolean canBurn(BlockState state){return false;}
    public static BlockState attached(Direction face,boolean soul){
        return BLOCK.defaultBlockState().setValue(FACE,face).setValue(SOUL,soul);
    }
    public static boolean soul(BlockState state){return state.is(BLOCK) && state.getValue(SOUL);}
    @Override protected boolean canSurvive(BlockState state,LevelReader world,BlockPos pos) {
        var face=state.getValue(FACE);
        var base=pos.relative(face);
        var support=world.getBlockState(base);
        return state.getValue(SOUL) ? SoulFireBlock.canSurviveOnBlock(support)
            : support.isFaceSturdy(world,base,face.getOpposite()) || TreeFire.canIgnite(support);
    }
    @Override protected BlockState updateShape(BlockState state,LevelReader world,ScheduledTickAccess ticks,
            BlockPos pos,Direction dir,BlockPos neighbor,BlockState other,RandomSource random) {
        return canSurvive(state,world,pos)?state:Blocks.AIR.defaultBlockState();
    }
    @Override protected void onPlace(BlockState state,Level world,BlockPos pos,BlockState old,boolean moved) {
        super.onPlace(state,world,pos,old,moved);
        if(!world.isClientSide() && !old.is(this)) world.scheduleTick(pos,this,30);
    }
    @Override protected void tick(BlockState state,ServerLevel world,BlockPos pos,RandomSource random) {
        var support=world.getBlockState(pos.relative(state.getValue(FACE)));
        if(TreeFire.wetTrough(support)){world.removeBlock(pos,false);return;}
        if(!state.getValue(SOUL) && world.dimension()==Level.NETHER && support.is(Blocks.NETHERRACK))return;
        var next=BaseFireBlock.getState(world,pos);
        if(!state.getValue(SOUL) && next.canSurvive(world,pos) && next.is(Blocks.FIRE)
                && (TreeFire.canIgnite(support) || next.getValue(FireBlock.PROPERTY_BY_DIRECTION.get(state.getValue(FACE)))))
            world.setBlockAndUpdate(pos,next);
        else world.removeBlock(pos,false);
    }
}
