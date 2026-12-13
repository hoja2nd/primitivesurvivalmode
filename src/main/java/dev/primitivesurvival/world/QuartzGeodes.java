package dev.primitivesurvival.world;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.GeodeBlockSettings;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.material.Fluids;

/** Reuse the one native geode placement, geometry and random stream; only its crystal material changes. */
public final class QuartzGeodes {
    public static final Map<String,Block> BLOCKS=new LinkedHashMap<>();
    private static final Map<Block,Block> MATERIALS=new IdentityHashMap<>();
    private static final Map<GeodeFeature,GeodeFeature> FEATURES=Collections.synchronizedMap(new WeakHashMap<>());
    private static Block add(String name,Block source,float height,float width){
        var id=Identifier.parse("primitive_survival:"+name);var props=BlockBehaviour.Properties.ofFullCopy(source).setId(ResourceKey.create(Registries.BLOCK,id)).mapColor(Blocks.QUARTZ_BLOCK.defaultBlockState().getMapColor(null,BlockPos.ZERO));
        Block block=source==Blocks.BUDDING_AMETHYST?new BuddingQuartz(props):source instanceof AmethystClusterBlock?new AmethystClusterBlock(height,width,props):new AmethystBlock(props);
        Registry.register(BuiltInRegistries.BLOCK,id,block);Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(block,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));BLOCKS.put(name,block);MATERIALS.put(source,block);return block;
    }
    public static void initialize(){
        add("quartz_geode_block",Blocks.AMETHYST_BLOCK,0,0);add("budding_quartz",Blocks.BUDDING_AMETHYST,0,0);
        add("small_quartz_bud",Blocks.SMALL_AMETHYST_BUD,3,8);add("medium_quartz_bud",Blocks.MEDIUM_AMETHYST_BUD,4,10);add("large_quartz_bud",Blocks.LARGE_AMETHYST_BUD,5,10);add("quartz_cluster",Blocks.AMETHYST_CLUSTER,7,10);
    }
    public static boolean quartzAt(long seed,BlockPos origin){return Math.floorMod(GeologyPlan.hash(seed^0x51A47E6E0DEL,origin.getX(),origin.getY(),origin.getZ()),5)<3;}
    public static boolean amethyst(GeodeFeature feature){return feature.blockSettings().innerPlacements().stream().anyMatch(s->s.is(Blocks.AMETHYST_CLUSTER));}
    public static void forEachAmethystBlock(Consumer<Block> action){MATERIALS.keySet().forEach(action);}
    @SuppressWarnings({"rawtypes","unchecked"})
    public static BlockState material(BlockState state){var block=MATERIALS.get(state.getBlock());if(block==null)return state;var result=block.defaultBlockState();for(Property p:state.getProperties())if(result.hasProperty(p))result=result.setValue(p,state.getValue(p));return result;}
    public static GeodeFeature quartz(GeodeFeature source){return FEATURES.computeIfAbsent(source,f->{
        var b=f.blockSettings();var settings=new GeodeBlockSettings(b.fillingProvider(),BlockStateProvider.holderOf(BLOCKS.get("quartz_geode_block")),BlockStateProvider.holderOf(BLOCKS.get("budding_quartz")),b.middleLayerProvider(),b.outerLayerProvider(),b.innerPlacements().stream().map(QuartzGeodes::material).toList(),b.cannotReplace(),b.invalidBlocks());
        return new GeodeFeature(settings,f.layerSettings(),f.crackSettings(),f.usePotentialPlacementsChance(),f.useAlternateLayer0Chance(),f.placementsRequireLayer0Alternate(),f.outerWallDistance(),f.distributionPoints(),f.pointOffset(),f.minGenOffset(),f.maxGenOffset(),f.noiseMultiplier(),f.invalidBlocksThreshold());
    });}
    public static final class BuddingQuartz extends BuddingAmethystBlock {
        BuddingQuartz(BlockBehaviour.Properties properties){super(properties);}
        @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
            if(random.nextInt(5)!=0)return;var direction=Direction.values()[random.nextInt(Direction.values().length)];var at=pos.relative(direction);var before=level.getBlockState(at);Block next=null;
            if(canClusterGrowAtState(before))next=BLOCKS.get("small_quartz_bud");
            else if(before.getValueOrElse(AmethystClusterBlock.FACING,direction)==direction){
                if(before.is(BLOCKS.get("small_quartz_bud")))next=BLOCKS.get("medium_quartz_bud");
                else if(before.is(BLOCKS.get("medium_quartz_bud")))next=BLOCKS.get("large_quartz_bud");
                else if(before.is(BLOCKS.get("large_quartz_bud")))next=BLOCKS.get("quartz_cluster");
            }
            if(next!=null)level.setBlockAndUpdate(at,next.defaultBlockState().setValue(AmethystClusterBlock.FACING,direction).setValue(AmethystClusterBlock.WATERLOGGED,before.getFluidState().is(Fluids.WATER)));
        }
    }
    private QuartzGeodes(){}
}
