package dev.primitivesurvival.world;
import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.ModItems;
import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class Pines {
    public static Block LOG,PLANKS,LEAVES,SAPLING,RESIN;
    private static final Map<net.minecraft.server.level.ServerLevel,List<BlockPos>> PENDING_RESIN=new IdentityHashMap<>();
    private static Identifier id(String name){return Identifier.parse("primitive_survival:"+name);}
    private static BlockBehaviour.Properties props(String name,Block base){return BlockBehaviour.Properties.ofFullCopy(base).setId(ResourceKey.create(Registries.BLOCK,id(name)));}
    private static Block item(String name,Block block){Registry.register(BuiltInRegistries.BLOCK,id(name),block);Registry.register(BuiltInRegistries.ITEM,id(name),new BlockItem(block,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id(name))).useBlockDescriptionPrefix().component(net.minecraft.core.component.DataComponents.COOKING_FUEL,new net.minecraft.world.item.component.CookingFuel(new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(300),new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1)))));return block;}
    public static void initialize(){
        LOG=item("pine_log",new PineLog(props("pine_log",Blocks.SPRUCE_LOG).randomTicks()));
        PLANKS=item("pine_planks",new Block(props("pine_planks",Blocks.SPRUCE_PLANKS)));
        LEAVES=item("pine_leaves",new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(),props("pine_leaves",Blocks.SPRUCE_LEAVES)));
        var feature=ResourceKey.create(Registries.FEATURE,id("pine_tree"));var grower=new TreeGrower("primitive_survival:pine",WeightedList.of(feature),WeightedList.of(),WeightedList.of(),feature);
        SAPLING=item("pine_sapling",new SaplingBlock(grower,props("pine_sapling",Blocks.SPRUCE_SAPLING)));
        RESIN=Registry.register(BuiltInRegistries.BLOCK,id("hardened_resin"),new ResinBlock(props("hardened_resin",Blocks.VINE).strength(0).noCollision().randomTicks()));
        Registry.register(BuiltInRegistries.FEATURE_TYPE,id("pine_tree"),PineFeature.CODEC);
        BiomeModifications.create(id("pine_woodland_order")).add(ModificationPhase.ADDITIONS,
            BiomeSelectors.foundInOverworld().and(context->{String key=context.getBiomeKey().identifier().getPath();return key.contains("forest")||key.contains("taiga");}),context->{
                var generation=context.getGenerationSettings();var step=GenerationStep.Decoration.VEGETAL_DECORATION;
                // Plant a mixed pine understory before vanilla crowns fill all suitable ground.
                // Preserve every existing keyed feature and its relative order.
                var existing=List.copyOf(generation.getFeatures(step));
                for(var placed:existing)placed.unwrapKey().ifPresent(generation::removeFeature);
                generation.addFeature(step,ResourceKey.create(Registries.PLACED_FEATURE,id("pine_tree")));
                for(var placed:existing)placed.unwrapKey().ifPresent(key->generation.addFeature(step,key));
            });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server->{var ready=new IdentityHashMap<>(PENDING_RESIN);PENDING_RESIN.clear();ready.forEach((world,pending)->{for(var pos:pending)Block.popResource(world,pos,new ItemStack(ModItems.RESIN));});});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->PENDING_RESIN.clear());
    }
    /** Resin is a flat log-side state, never a separate protruding object. */
    public static final class PineLog extends RotatedPillarBlock {
        public static final IntegerProperty RESIN_LEVEL=IntegerProperty.create("resin_level",0,3);
        PineLog(BlockBehaviour.Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(RESIN_LEVEL,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(RESIN_LEVEL);}
        public static boolean exposed(LevelReader world,BlockPos pos) {
            boolean open=false;
            for(var face:Direction.Plane.HORIZONTAL){var adjacent=world.getBlockState(pos.relative(face));if(adjacent.is(net.minecraft.tags.BlockTags.LEAVES))return false;open|=adjacent.isAir();}
            return open;
        }
        private static boolean livingTree(LevelReader world,BlockPos pos) {
            var root=pos.mutable();int depth=0;
            while(depth++<16&&world.getBlockState(root.below()).is(LOG))root.move(Direction.DOWN);
            var ground=world.getBlockState(root.below());if(!ground.is(net.minecraft.tags.BlockTags.DIRT)&&!ground.is(Blocks.GRASS_BLOCK)&&!ground.is(Blocks.PODZOL))return false;
            for(int y=1;y<=16;y++){var state=world.getBlockState(pos.above(y));if(state.is(LOG))continue;return state.is(net.minecraft.tags.BlockTags.LEAVES);}
            return false;
        }
        @Override protected void randomTick(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,RandomSource random) {
            if(!exposed(world,pos)) { if(state.getValue(RESIN_LEVEL)>0)world.setBlock(pos,state.setValue(RESIN_LEVEL,0),2);return; }
            if(state.getValue(AXIS)==Direction.Axis.Y&&state.getValue(RESIN_LEVEL)<3&&livingTree(world,pos)&&random.nextInt(ResinRules.regrowthOneIn())==0)
                world.setBlock(pos,state.setValue(RESIN_LEVEL,state.getValue(RESIN_LEVEL)+1),2);
        }
        @Override protected BlockState updateShape(BlockState state,LevelReader world,ScheduledTickAccess ticks,BlockPos pos,Direction side,BlockPos next,BlockState neighbour,RandomSource random) {
            var updated=super.updateShape(state,world,ticks,pos,side,next,neighbour,random);
            return neighbour.is(net.minecraft.tags.BlockTags.LEAVES)&&side.getAxis().isHorizontal()?updated.setValue(RESIN_LEVEL,0):updated;
        }
        private InteractionResult harvest(BlockState state,Level world,BlockPos pos,Player player) {
            if(state.getValue(RESIN_LEVEL)<3)return InteractionResult.PASS;
            if(!world.isClientSide()&&world.getBlockState(pos).getValue(RESIN_LEVEL)==3) {
                world.setBlock(pos,state.setValue(RESIN_LEVEL,0),3);var resin=new ItemStack(ModItems.RESIN);
                dropResin(world,pos,player,resin);
                world.playSound(null,pos,net.minecraft.sounds.SoundEvents.HONEY_BLOCK_BREAK,net.minecraft.sounds.SoundSource.BLOCKS,.6F,1);
            }
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){return harvest(state,world,pos,player);}
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level world,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){return state.getValue(RESIN_LEVEL)==3?harvest(state,world,pos,player):super.useItemOn(stack,state,world,pos,player,hand,hit);}
    }
    private static void dropResin(Level world,BlockPos pos,Player player,ItemStack stack){
        var direction=player.position().subtract(net.minecraft.world.phys.Vec3.atCenterOf(pos));direction=new net.minecraft.world.phys.Vec3(direction.x,0,direction.z).normalize();if(direction.lengthSqr()<.01)direction=new net.minecraft.world.phys.Vec3(0,0,1);
        var at=net.minecraft.world.phys.Vec3.atCenterOf(pos).add(direction.scale(.7));var drop=new net.minecraft.world.entity.item.ItemEntity(world,at.x,at.y,at.z,stack);drop.setDeltaMovement(direction.scale(.18).add(0,.12,0));drop.setDefaultPickUpDelay();world.addFreshEntity(drop);
    }
    /** Nonblocking upgrade of old attached resin, including chunk-edge trunks. */
    public static boolean migrateResin(net.minecraft.server.level.ServerLevel world,net.minecraft.world.level.chunk.LevelChunk chunk,BlockPos pos) {
        var state=chunk.getBlockState(pos);if(!state.is(RESIN))return false;
        var trunk=pos.relative(state.getValue(ResinBlock.FACING).getOpposite());
        var target=world.getChunkSource().getChunkNow(Math.floorDiv(trunk.getX(),16),Math.floorDiv(trunk.getZ(),16));
        if(Math.floorDiv(trunk.getX(),16)==chunk.getPos().x()&&Math.floorDiv(trunk.getZ(),16)==chunk.getPos().z())target=chunk;
        if(target==null)return false;
        var log=target.getBlockState(trunk);
        if(log.is(LOG)&&log.getValue(PineLog.RESIN_LEVEL)<3)target.setBlockState(trunk,log.setValue(PineLog.RESIN_LEVEL,3),Block.UPDATE_CLIENTS);
        else PENDING_RESIN.computeIfAbsent(world,key->new ArrayList<>()).add(pos.immutable());
        chunk.setBlockState(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);return true;
    }
    public static final class ResinBlock extends Block {
        public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
        ResinBlock(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
        @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext context){return switch(state.getValue(FACING)){case NORTH->Block.box(5,4,14,11,11,16);case SOUTH->Block.box(5,4,0,11,11,2);case EAST->Block.box(0,4,5,2,11,11);default->Block.box(14,4,5,16,11,11);};}
        @Override protected boolean canSurvive(BlockState state,LevelReader world,BlockPos pos){return world.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).is(LOG);}
        @Override protected BlockState updateShape(BlockState state,LevelReader world,ScheduledTickAccess ticks,BlockPos pos,Direction side,BlockPos next,BlockState neighbour,RandomSource random){return canSurvive(state,world,pos)?state:Blocks.AIR.defaultBlockState();}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){if(!world.isClientSide()&&world.getBlockState(pos).is(this)){world.removeBlock(pos,false);var resin=new ItemStack(ModItems.RESIN);dropResin(world,pos,player,resin);}return InteractionResult.SUCCESS;}
        @Override protected void randomTick(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,RandomSource random){migrateResin(world,world.getChunkAt(pos),pos);}
    }
    public static final class PineFeature implements Feature {
        public static final MapCodec<PineFeature> CODEC=MapCodec.unit(new PineFeature());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos pos){
            if(dev.primitivesurvival.tribes.CampClearings.blocked(world,pos,3))return false;
            var ground=world.getBlockState(pos.below());if(!ground.is(net.minecraft.tags.BlockTags.DIRT)&&!ground.is(Blocks.GRASS_BLOCK)&&!ground.is(Blocks.PODZOL))return false;
            int height=7+random.nextInt(3);
            for(int y=0;y<=height+1;y++){int radius=y<3?0:3;for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                var at=pos.offset(x,y,z);var state=world.getBlockState(at);if(!world.ensureCanWrite(at)||(!state.isAir()&&!state.is(net.minecraft.tags.BlockTags.LEAVES)&&!state.is(net.minecraft.tags.BlockTags.REPLACEABLE_BY_TREES)&&!state.is(SAPLING)))return false;
            }}
            for(int y=0;y<height;y++)world.setBlock(pos.above(y),LOG.defaultBlockState(),2);
            for(int y=3;y<=height+1;y++){int r=Math.min(3,(height+2-y)/2);for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if((x==0&&z==0&&y<height)||(Math.abs(x)==r&&Math.abs(z)==r&&r>1))continue;
                world.setBlock(pos.offset(x,y,z),LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE,Math.min(6,Math.abs(x)+Math.abs(z)+1)),2);
            }}
            // Saplings grow in ServerLevel and start empty. Natural decoration uses WorldGenRegion.
            if(!(world instanceof net.minecraft.server.level.ServerLevel))for(int y=0;y<height;y++)if(PineLog.exposed(world,pos.above(y))&&random.nextFloat()<ResinRules.naturalMatureChance())
                world.setBlock(pos.above(y),LOG.defaultBlockState().setValue(PineLog.RESIN_LEVEL,3),2);
            return true;
        }
    }
}
