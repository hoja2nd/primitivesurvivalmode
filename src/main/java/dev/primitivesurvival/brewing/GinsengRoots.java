package dev.primitivesurvival.brewing;

import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.shapes.*;

/** The buried soil owns the root and age; removing foliage never harvests or deletes it. */
public final class GinsengRoots {
    public static final IntegerProperty AGE=IntegerProperty.create("age",0,3);
    public static Block SOIL;
    public static BlockEntityType<RootEntity> TYPE;
    public static void initialize(){var id=Identifier.parse("primitive_survival:ginseng_soil");SOIL=Registry.register(BuiltInRegistries.BLOCK,id,new RootSoil(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).setId(ResourceKey.create(Registries.BLOCK,id)).randomTicks()));TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id,net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(RootEntity::new,SOIL).build());}
    public static boolean wild(WorldGenLevel world,BlockPos shoot){
        var base=world.getBlockState(shoot.below());if(!base.is(Blocks.DIRT)&&!base.is(Blocks.GRASS_BLOCK))return false;if(!world.isEmptyBlock(shoot))return false;
        world.setBlock(shoot.below(),SOIL.defaultBlockState().setValue(AGE,3),2);world.setBlock(shoot,HerbPlants.GINSENG.defaultBlockState().setValue(AGE,3),2);return true;
    }
    private static void advance(ServerLevel world,BlockPos root){
        var state=world.getBlockState(root);if(!state.is(SOIL))return;var top=world.getBlockState(root.above());
        if(!top.is(HerbPlants.GINSENG)&&!top.isAir())return;
        int age=Math.min(3,(top.is(HerbPlants.GINSENG)?top.getValue(AGE):0)+1);world.setBlock(root,state.setValue(AGE,Math.max(state.getValue(AGE),age)),2);world.setBlock(root.above(),HerbPlants.GINSENG.defaultBlockState().setValue(AGE,age),2);
    }
    public static final class PlantingItem extends Item {
        public PlantingItem(Properties p){super(p);}
        @Override public InteractionResult useOn(UseOnContext context){
            var w=context.getLevel();var root=context.getClickedPos();var p=context.getPlayer();
            if(context.getClickedFace()!=Direction.UP||!w.getBlockState(root).is(Blocks.DIRT)||!w.isEmptyBlock(root.above())||p==null||!w.mayInteract(p,root))return InteractionResult.PASS;
            if(!w.isClientSide()){
                w.setBlock(root,SOIL.defaultBlockState(),3);w.setBlock(root.above(),HerbPlants.GINSENG.defaultBlockState(),3);context.getItemInHand().consume(1,p);
                w.playSound(null,root,net.minecraft.sounds.SoundEvents.CROP_PLANTED,net.minecraft.sounds.SoundSource.BLOCKS,1,1);
            }return InteractionResult.SUCCESS;
        }
    }
    public static final class RootSoil extends BaseEntityBlock {
        RootSoil(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(AGE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AGE);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState state){return new RootEntity(p,state);}
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos p,RandomSource r){
            if(w.isEmptyBlock(p.above()))w.setBlock(p.above(),HerbPlants.GINSENG.defaultBlockState(),3);
        }
    }
    public static final class RootEntity extends BlockEntity {
        public long floweredSince=-1,lastSpread=-1;
        public RootEntity(BlockPos p,BlockState s){super(TYPE,p,s);}
        // Legacy flowering/spread timestamps remain readable, but roots have no spreading ticker.
        @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);out.putLong("FloweredSince",floweredSince);out.putLong("LastSpread",lastSpread);}
        @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);floweredSince=in.getLongOr("FloweredSince",-1);lastSpread=in.getLongOr("LastSpread",-1);}
    }
    public static final class Shoot extends VegetationBlock implements BonemealableBlock {
        public Shoot(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(AGE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AGE);}
        @Override protected boolean mayPlaceOn(BlockState state,BlockGetter w,BlockPos p){return state.is(SOIL)||state.is(Blocks.DIRT)||state.is(Blocks.GRASS_BLOCK);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return Block.column(12,0,new int[]{2,5,10,14}[s.getValue(AGE)]);}
        @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos p,RandomSource r){
            var root=w.getBlockState(p.below());if(!root.is(SOIL)){if(root.is(Blocks.DIRT)||root.is(Blocks.GRASS_BLOCK))w.setBlock(p.below(),SOIL.defaultBlockState().setValue(AGE,s.getValue(AGE)),2);return;}
            int chance=BrewingData.data().getAsJsonObject("ginseng_growth").get("random_tick_chance").getAsInt();if(s.getValue(AGE)<3&&r.nextInt(chance)==0)advance(w,p.below());
        }
        @Override public boolean isValidBonemealTarget(LevelReader w,BlockPos p,BlockState s,BonemealSource source){return s.getValue(AGE)<3&&w.getBlockState(p.below()).is(SOIL);}
        @Override public boolean isBonemealSuccess(Level w,RandomSource r,BlockPos p,BlockState s,BonemealSource source){return true;}
        @Override public void performBonemeal(ServerLevel w,RandomSource r,BlockPos p,BlockState s,BonemealSource source){advance(w,p.below());}
    }
}
