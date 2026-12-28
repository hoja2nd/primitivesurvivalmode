package dev.primitivesurvival.brewing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.tags.BlockTags;

/** One transactional woody structure for both native sapling growth and natural decoration. */
public final class HerbTrees {
    public static Block TEA_LOG,TEA_LEAVES,COCA_LOG,COCA_LEAVES;
    public static Block TEA_PLANKS,COCA_PLANKS;
    private static Block register(String name,Block block){
        var id=Identifier.parse("primitive_survival:"+name);
        Registry.register(BuiltInRegistries.BLOCK,id,block);
        HerbPlants.blockItem(name,block);
        return block;
    }
    private static BlockBehaviour.Properties properties(String name,Block base){return BlockBehaviour.Properties.ofFullCopy(base).setId(ResourceKey.create(Registries.BLOCK,Identifier.parse("primitive_survival:"+name)));}
    public static void initialize(){
        TEA_LOG=register("tea_log",new RotatedPillarBlock(properties("tea_log",Blocks.OAK_LOG)));COCA_LOG=register("coca_log",new RotatedPillarBlock(properties("coca_log",Blocks.OAK_LOG)));
        TEA_PLANKS=register("tea_planks",new Block(properties("tea_planks",Blocks.BIRCH_PLANKS)));
        COCA_PLANKS=register("coca_planks",new Block(properties("coca_planks",Blocks.JUNGLE_PLANKS)));
        TEA_LEAVES=register("tea_leaf_block",new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(),properties("tea_leaf_block",Blocks.OAK_LEAVES)));
        COCA_LEAVES=register("coca_leaf_block",new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(),properties("coca_leaf_block",Blocks.OAK_LEAVES)));
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Identifier.parse("primitive_survival:herbal_tree"),TreeFeature.CODEC);
    }
    public record TreeFeature(String kind) implements Feature {
        public static final MapCodec<TreeFeature> CODEC=Codec.STRING.fieldOf("kind").xmap(TreeFeature::new,TreeFeature::kind);
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin){return grow(world,origin,random,kind);}
    }
    private static void log(Map<BlockPos,BlockState> plan,BlockPos p,Block block,Direction.Axis axis){plan.put(p,block.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis));}
    private static void leaf(Map<BlockPos,BlockState> plan,BlockPos p,Block leaves){plan.putIfAbsent(p,leaves.defaultBlockState());}
    private static void crown(Map<BlockPos,BlockState> plan,BlockPos center,Block leaves,int radius,int vertical){
        for(int y=-vertical;y<=vertical;y++)for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if((double)(x*x+z*z)/(radius*radius)+(double)(y*y)/(vertical*vertical)<=1.18)leaf(plan,center.offset(x,y,z),leaves);
    }
    private static void branch(Map<BlockPos,BlockState> plan,BlockPos from,BlockPos to,Block log){
        int dx=to.getX()-from.getX(),dy=to.getY()-from.getY(),dz=to.getZ()-from.getZ(),n=Math.max(Math.abs(dx),Math.max(Math.abs(dy),Math.abs(dz)));BlockPos last=from;
        for(int i=0;i<=n;i++){
            var target=from.offset(Math.round((float)dx*i/Math.max(1,n)),Math.round((float)dy*i/Math.max(1,n)),Math.round((float)dz*i/Math.max(1,n)));
            // Face-connected steps keep native leaf-distance propagation intact on diagonal limbs.
            for(var axis:Direction.Axis.values())while(axis.choose(last.getX(),last.getY(),last.getZ())!=axis.choose(target.getX(),target.getY(),target.getZ())){
                int step=Integer.signum(axis.choose(target.getX(),target.getY(),target.getZ())-axis.choose(last.getX(),last.getY(),last.getZ()));last=last.relative(Direction.fromAxisAndDirection(axis,step>0?Direction.AxisDirection.POSITIVE:Direction.AxisDirection.NEGATIVE));log(plan,last,log,axis);
            }log(plan,target,log,dx==0&&dz==0?Direction.Axis.Y:Math.abs(dx)>Math.abs(dz)?Direction.Axis.X:Direction.Axis.Z);
        }
    }
    public static boolean grow(WorldGenLevel world,BlockPos origin,RandomSource random,String kind){
        if(!Set.of("tea","coca","willow").contains(kind))throw new IllegalArgumentException("Tree species "+kind);
        int canopyReach=BrewingData.data().getAsJsonObject("trees").getAsJsonObject(kind).get("radius").getAsInt()+3;
        if(dev.primitivesurvival.tribes.CampClearings.blocked(world,origin,canopyReach))return false;
        var soil=world.getBlockState(origin.below());if(!soil.is(BlockTags.DIRT)&&!soil.is(Blocks.GRASS_BLOCK)&&!soil.is(Blocks.MUD))return false;
        var rule=BrewingData.data().getAsJsonObject("trees").getAsJsonObject(kind);int h=rule.get("min_height").getAsInt()+random.nextInt(rule.get("height_variation").getAsInt()+1);
        Block trunk=kind.equals("tea")?TEA_LOG:kind.equals("coca")?COCA_LOG:HerbPlants.WILLOW_LOG,leaves=kind.equals("tea")?TEA_LEAVES:kind.equals("coca")?COCA_LEAVES:HerbPlants.WILLOW_LEAVES;
        var plan=new LinkedHashMap<BlockPos,BlockState>();for(int y=0;y<h;y++)log(plan,origin.above(y),trunk,Direction.Axis.Y);
        if(kind.equals("willow")){
            int radius=rule.get("radius").getAsInt();crown(plan,origin.above(h-2),leaves,radius-2,3);
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}}){
                int reach=d[0]!=0&&d[1]!=0?radius-2:radius;var end=origin.offset(d[0]*reach,h-4+random.nextInt(2),d[1]*reach);branch(plan,origin.above(h-7),end,trunk);crown(plan,end,leaves,3,2);
                var droop=end.below(rule.get("droop_depth").getAsInt());branch(plan,end,droop,trunk);
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(Math.abs(x)+Math.abs(z)<=3){int length=3+random.nextInt(3);for(int y=end.getY()+1;y>=droop.getY()-length+1;y--)leaf(plan,new BlockPos(end.getX()+x,y,end.getZ()+z),leaves);}
            }
        }else{
            int radius=rule.get("radius").getAsInt();crown(plan,origin.above(h-1),leaves,radius,2);
            for(var d:Direction.Plane.HORIZONTAL){var end=origin.above(kind.equals("tea")?h-2:h-3).relative(d,radius-1);branch(plan,origin.above(2),end,trunk);crown(plan,end,leaves,2,1);}
        }
        // Distances are calculated from the exact connected timber, so broad crowns and pendulous leaves do not decay immediately.
        var distances=new HashMap<BlockPos,Integer>();var queue=new ArrayDeque<BlockPos>();
        plan.forEach((p,s)->{if(s.is(trunk)){distances.put(p,0);queue.add(p);}});
        while(!queue.isEmpty()){var p=queue.remove();int next=distances.get(p)+1;if(next>6)continue;for(var d:Direction.values()){var at=p.relative(d);if(plan.containsKey(at)&&!distances.containsKey(at)){distances.put(at,next);queue.add(at);}}}
        plan.entrySet().removeIf(e->e.getValue().is(leaves)&&!distances.containsKey(e.getKey()));
        for(var e:plan.entrySet()){
            var p=e.getKey();var before=world.getBlockState(p);if(!world.isInsideBuildHeight(p)||!world.ensureCanWrite(p)||!world.getFluidState(p).isEmpty()||!before.isAir()&&!before.is(BlockTags.LEAVES)&&!before.is(BlockTags.REPLACEABLE_BY_TREES)&&!(before.getBlock() instanceof SaplingBlock))return false;
        }
        for(var e:plan.entrySet()){var state=e.getValue();if(state.is(leaves))state=state.setValue(LeavesBlock.DISTANCE,distances.get(e.getKey()));world.setBlock(e.getKey(),state,Block.UPDATE_CLIENTS);}
        return true;
    }
}
