package dev.primitivesurvival.world;
import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.brewing.HerbPlants;
import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.tags.BlockTags;

/** A new decorative species; existing terrain and tree distributions are not rewritten. */
public final class Yews {
    public static Block LOG,LEAVES,SAPLING,PLANKS,WILLOW_PLANKS,BRANCHES;
    public static Item BRANCH;
    private static Identifier id(String n){return Identifier.parse("primitive_survival:"+n);}
    private static BlockBehaviour.Properties props(String n,Block base){return BlockBehaviour.Properties.ofFullCopy(base).setId(ResourceKey.create(Registries.BLOCK,id(n)));}
    private static Block block(String n,Block b){Registry.register(BuiltInRegistries.BLOCK,id(n),b);var p=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id(n))).useBlockDescriptionPrefix();if(n.endsWith("log")||n.endsWith("planks"))p.component(net.minecraft.core.component.DataComponents.COOKING_FUEL,new net.minecraft.world.item.component.CookingFuel(new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(300),new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1)));Registry.register(BuiltInRegistries.ITEM,id(n),new BlockItem(b,p));return b;}
    public static void initialize(){
        LOG=block("yew_log",new RotatedPillarBlock(props("yew_log",Blocks.SPRUCE_LOG)));
        LEAVES=block("yew_leaves",new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(),props("yew_leaves",Blocks.SPRUCE_LEAVES)));
        PLANKS=block("yew_planks",new Block(props("yew_planks",Blocks.OAK_PLANKS)));
        WILLOW_PLANKS=block("willow_planks",new Block(props("willow_planks",Blocks.BIRCH_PLANKS)));
        var feature=ResourceKey.create(Registries.FEATURE,id("yew_tree"));var grower=new TreeGrower("primitive_survival:yew",WeightedList.of(feature),WeightedList.of(),WeightedList.of(),feature);
        SAPLING=block("yew_sapling",new SaplingBlock(grower,props("yew_sapling",Blocks.SPRUCE_SAPLING)));
        BRANCH=Registry.register(BuiltInRegistries.ITEM,id("yew_branch"),new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id("yew_branch"))).component(net.minecraft.core.component.DataComponents.COOKING_FUEL,new net.minecraft.world.item.component.CookingFuel(new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(100),new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1)))));
        BRANCHES=Registry.register(BuiltInRegistries.BLOCK,id("yew_branches"),new YewBranchBlock(props("yew_branches",Blocks.DEAD_BUSH).noCollision().noOcclusion().strength(0)));
        Registry.register(BuiltInRegistries.FEATURE_TYPE,id("yew_tree"),YewFeature.CODEC);
        BiomeModifications.create(id("yew_canopy_order")).add(ModificationPhase.ADDITIONS,BiomeSelectors.foundInOverworld().and(c->{String n=c.getBiomeKey().identifier().getPath();return n.contains("forest")||n.contains("taiga")||n.equals("meadow");}),c->{var g=c.getGenerationSettings();var step=GenerationStep.Decoration.VEGETAL_DECORATION;var existing=List.copyOf(g.getFeatures(step));for(var f:existing)f.unwrapKey().ifPresent(g::removeFeature);g.addFeature(step,ResourceKey.create(Registries.PLACED_FEATURE,id("yew_tree")));for(var f:existing)f.unwrapKey().ifPresent(k->g.addFeature(step,k));});
    }
    private static void timber(Map<BlockPos,BlockState> plan,BlockPos at,Direction.Axis axis){plan.put(at,LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis));}
    private static void limb(Map<BlockPos,BlockState> plan,BlockPos start,BlockPos end){
        var at=start;while(!at.equals(end)){int dx=Integer.compare(end.getX(),at.getX()),dy=Integer.compare(end.getY(),at.getY()),dz=Integer.compare(end.getZ(),at.getZ());if(dx!=0){at=at.offset(dx,0,0);timber(plan,at,Direction.Axis.X);}if(dz!=0){at=at.offset(0,0,dz);timber(plan,at,Direction.Axis.Z);}if(dy!=0){at=at.above(dy);timber(plan,at,Direction.Axis.Y);}}
    }
    public static Map<BlockPos,BlockState> plan(BlockPos origin,long seed){
        var r=RandomSource.create(seed);int h=15+r.nextInt(6);var plan=new LinkedHashMap<BlockPos,BlockState>();
        for(int y=0;y<h;y++)for(int x=0;x<2;x++)for(int z=0;z<2;z++)timber(plan,origin.offset(x,y,z),Direction.Axis.Y);
        for(int layer=0;layer<3;layer++)for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}}){int reach=4+r.nextInt(3),by=h-10+layer*3+r.nextInt(2);var end=origin.offset(d[0]*reach,by+2,d[1]*reach);limb(plan,origin.offset(d[0]>0?1:0,by,d[1]>0?1:0),end);int radius=3+r.nextInt(2);
            for(int y=-2;y<=2;y++)for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if((double)(x*x+z*z)/(radius*radius)+(double)(y*y)/6<=1.1)plan.putIfAbsent(end.offset(x,y,z),LEAVES.defaultBlockState());
        }
        for(int y=-2;y<=2;y++)for(int x=-4;x<=5;x++)for(int z=-4;z<=5;z++)if((x*x+z*z)/20.0+y*y/6.0<=1.1)plan.putIfAbsent(origin.offset(x,h-2+y,z),LEAVES.defaultBlockState());
        var distances=new HashMap<BlockPos,Integer>();var queue=new ArrayDeque<BlockPos>();plan.forEach((p,s)->{if(s.is(LOG)){distances.put(p,0);queue.add(p);}});while(!queue.isEmpty()){var p=queue.remove();int n=distances.get(p)+1;if(n>6)continue;for(var d:Direction.values()){var next=p.relative(d);if(plan.containsKey(next)&&!distances.containsKey(next)){distances.put(next,n);queue.add(next);}}}
        plan.entrySet().removeIf(e->e.getValue().is(LEAVES)&&!distances.containsKey(e.getKey()));plan.replaceAll((p,s)->s.is(LEAVES)?s.setValue(LeavesBlock.DISTANCE,distances.get(p)):s);return plan;
    }
    public static boolean grow(WorldGenLevel world,BlockPos origin,RandomSource random){
        if(dev.primitivesurvival.tribes.CampClearings.blocked(world,origin,11))return false;
        var plan=plan(origin,random.nextLong());for(int x=0;x<2;x++)for(int z=0;z<2;z++){var at=origin.offset(x,-1,z);var s=world.getBlockState(at);if(!s.is(BlockTags.DIRT)&&!s.is(Blocks.GRASS_BLOCK)&&!s.is(Blocks.PODZOL)){audit(origin,"soil "+at+" "+s);return false;}}
        for(var e:plan.entrySet()){var p=e.getKey();var s=world.getBlockState(p);if(!world.ensureCanWrite(p)||(!s.isAir()&&!s.is(BlockTags.LEAVES)&&!s.is(BlockTags.REPLACEABLE_BY_TREES)&&!s.is(SAPLING))){audit(origin,"obstruction "+p+" "+s);return false;}}
        plan.forEach((p,s)->world.setBlock(p,s,2));
        // At most two long fallen branches per new natural tree, never an unbounded tree ticker.
        if(!(world instanceof net.minecraft.server.level.ServerLevel))for(int i=0,n=1+random.nextInt(2);i<n;i++){int x=random.nextInt(17)-8,z=random.nextInt(17)-8;if(x*x+z*z<16)continue;var p=world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,origin.offset(x,0,z));for(int j=0;j<30&&(world.getBlockState(p.below()).is(BlockTags.LEAVES)||world.getBlockState(p.below()).is(BlockTags.LOGS)||world.isEmptyBlock(p.below()));j++)p=p.below();if(world.getBlockState(p.below()).is(BlockTags.DIRT)||world.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)||world.getBlockState(p.below()).is(Blocks.PODZOL))YewBranchBlock.place(world,p,Direction.Plane.HORIZONTAL.getRandomDirection(random));}
        audit(origin,"grown "+plan.size());return true;
    }
    private static void audit(BlockPos origin,String result){if(Boolean.getBoolean("primitive.yewAudit"))dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_YEW_AUDIT root={} {}",origin,result);}
    public static final class YewFeature implements Feature {
        public static final MapCodec<YewFeature> CODEC=MapCodec.unit(new YewFeature());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel w,ChunkGenerator g,RandomSource r,BlockPos p){return grow(w,p,r);}
    }
}
