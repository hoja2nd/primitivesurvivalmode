package dev.primitivesurvival.brewing;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.*;

/** Decorative patches only; leaves, terrain noise, caves and existing chunks are preserved. */
public final class HerbPlants {
    public static final EmmerCrop CROP=register("emmer_crop",new EmmerCrop(props("emmer_crop").noCollision().noOcclusion().randomTicks().sound(SoundType.CROP)));
    public static final Item SEEDS=blockItem("emmer_seeds",CROP);
    public static final Block WILD=plant("wild_emmer");
    public static final Block CHILI=plant("wild_chili"),TEA=sapling("tea_bush","tea_tree"),COCA=sapling("coca_bush","coca_tree"),GINSENG=register("wild_ginseng",new GinsengRoots.Shoot(props("wild_ginseng").noCollision().noOcclusion().randomTicks().sound(SoundType.CROP)));
    public static final BooleanProperty BARK=BooleanProperty.create("bark");
    public static final Block WILLOW_LOG=register("willow_log",new WillowLog(props("willow_log").strength(2).sound(SoundType.WOOD).ignitedByLava()));
    public static final Block WILLOW_LEAVES=register("willow_leaves",new LeavesBlock(net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer.noAmbientSound(),BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).setId(key("willow_leaves"))));
    public static final Block WILLOW_SAPLING=sapling("willow_sapling","willow_tree");
    private static Block sapling(String name,String feature){var tree=ResourceKey.create(Registries.FEATURE,Identifier.parse("primitive_survival:"+feature));return register(name,new SaplingBlock(new net.minecraft.world.level.block.grower.TreeGrower("primitive_survival:"+feature,net.minecraft.util.random.WeightedList.of(tree),net.minecraft.util.random.WeightedList.of(),net.minecraft.util.random.WeightedList.of(),tree),BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).setId(key(name))));}
    private static ResourceKey<Block> key(String name){return ResourceKey.create(Registries.BLOCK,Identifier.parse("primitive_survival:"+name));}
    private static BlockBehaviour.Properties props(String name){return BlockBehaviour.Properties.of().setId(key(name));}
    private static <T extends Block>T register(String name,T b){return Registry.register(BuiltInRegistries.BLOCK,Identifier.parse("primitive_survival:"+name),b);}
    static Item blockItem(String name,Block b){
        var id=Identifier.parse("primitive_survival:"+name);
        var props=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id));
        if(!name.equals("emmer_seeds"))props.useBlockDescriptionPrefix();
        if(b instanceof RotatedPillarBlock || name.endsWith("_planks"))props.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
        return Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(b,props));
    }
    private static Block plant(String name){return register(name,new VegetationBlock(props(name).noCollision().noOcclusion().instabreak().sound(SoundType.GRASS)){});}
    public static void initialize(){
        HerbTrees.initialize();GinsengRoots.initialize();blockItem("willow_sapling",WILLOW_SAPLING);
        for(var entry:Map.of("wild_emmer",WILD,"wild_chili",CHILI,"tea_bush",TEA,"coca_bush",COCA,"wild_ginseng",GINSENG,"willow_log",WILLOW_LOG,"willow_leaves",WILLOW_LEAVES).entrySet())blockItem(entry.getKey(),entry.getValue());
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Identifier.parse("primitive_survival:wild_herbs"),HerbFeature.CODEC);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),GenerationStep.Decoration.VEGETAL_DECORATION,
            ResourceKey.create(Registries.PLACED_FEATURE,Identifier.parse("primitive_survival:wild_herbs")));
    }
    public static final class EmmerCrop extends CropBlock {
        EmmerCrop(BlockBehaviour.Properties p){super(p);}
        @Override protected net.minecraft.world.level.ItemLike getBaseSeedId(){return BrewingItems.EMMER;}
        @Override protected boolean mayPlaceOn(BlockState s,BlockGetter w,BlockPos p){return s.is(Blocks.DIRT)||s.is(Blocks.FARMLAND);}
    }
    public static final class WillowLog extends RotatedPillarBlock {
        WillowLog(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(AXIS,Direction.Axis.Y).setValue(BARK,true));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(BARK);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState state,Level w,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
            if(!state.getValue(BARK)||!dev.primitivesurvival.crafting.ToolFunctions.of(held).contains("axe"))return super.useItemOn(held,state,w,p,player,hand,hit);
            if(!w.isClientSide()){
                w.setBlock(p,state.setValue(BARK,false),3);Block.popResource(w,p,new ItemStack(BrewingItems.WILLOW));
                w.playSound(null,p,net.minecraft.sounds.SoundEvents.AXE_STRIP.value(),net.minecraft.sounds.SoundSource.BLOCKS,1,1);
                player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(held.getItem()));
                held.hurtAndBreak(1,player,hand==InteractionHand.MAIN_HAND?net.minecraft.world.entity.EquipmentSlot.MAINHAND:net.minecraft.world.entity.EquipmentSlot.OFFHAND);
            }
            return InteractionResult.SUCCESS;
        }
    }
    public static final class HerbFeature implements Feature {
        public static final MapCodec<HerbFeature> CODEC=MapCodec.unit(new HerbFeature());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel w,ChunkGenerator generator,RandomSource random,BlockPos origin){
            BlockPos p=origin;
            for(int i=0;i<32&&(w.isEmptyBlock(p.below())||w.getBlockState(p.below()).is(BlockTags.LEAVES));i++)p=p.below();
            if(!w.isEmptyBlock(p)&&(!w.getBlockState(p).canBeReplaced()||!w.getFluidState(p).isEmpty()))return false;
            String biome=w.getBiome(p).unwrapKey().map(k->k.identifier().toString()).orElse("");
            var habitats=BrewingData.data().getAsJsonObject("habitats");
            for(var entry:habitats.entrySet()){
                var rule=entry.getValue().getAsJsonObject();
                if(rule.getAsJsonArray("biomes").asList().stream().noneMatch(v->v.getAsString().equals(biome)))continue;
                if(p.getY()<rule.get("min_y").getAsInt()||p.getY()>rule.get("max_y").getAsInt()||random.nextInt(rule.get("rarity").getAsInt())!=0)continue;
                if(rule.has("water_radius")&&!nearWater(w,p,rule.get("water_radius").getAsInt()))continue;
                if(rule.has("shade")&&rule.get("shade").getAsBoolean()&&w.canSeeSky(p))continue;
                if(Set.of("willow","tea","coca").contains(entry.getKey()))return HerbTrees.grow(w,p,random,entry.getKey());
                if(entry.getKey().equals("ginseng"))return GinsengRoots.wild(w,p);
                if(entry.getKey().equals("reishi"))return reishi(w,p);
                Block block=switch(entry.getKey()){case "emmer"->WILD;case "chili"->CHILI;case "tea"->TEA;case "coca"->COCA;case "ginseng"->GINSENG;default->null;};
                if(block!=null&&block.defaultBlockState().canSurvive(w,p)){w.setBlock(p,block.defaultBlockState(),2);return true;}
            }
            return false;
        }
        private static boolean nearWater(WorldGenLevel w,BlockPos p,int radius){
            for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)for(int y=-2;y<=0;y++)if(w.getFluidState(p.offset(x,y,z)).is(net.minecraft.tags.FluidTags.WATER))return true;return false;
        }
        private static boolean willow(WorldGenLevel w,BlockPos p,RandomSource random){
            var soil=w.getBlockState(p.below());if(!soil.is(BlockTags.DIRT)&&!soil.is(Blocks.GRASS_BLOCK)&&!soil.is(Blocks.MUD))return false;
            int h=4+random.nextInt(2);
            for(int y=0;y<h+2;y++)for(int x=y>=h-2?-2:0;x<=(y>=h-2?2:0);x++)for(int z=y>=h-2?-2:0;z<=(y>=h-2?2:0);z++){
                var state=w.getBlockState(p.offset(x,y,z));if(!state.isAir()&&!state.is(BlockTags.LEAVES)&&(!state.canBeReplaced()||!state.getFluidState().isEmpty()))return false;
            }
            for(int y=0;y<h;y++)w.setBlock(p.above(y),WILLOW_LOG.defaultBlockState(),2);
            for(int y=h-2;y<=h+1;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                if(x==0&&z==0&&y<h||Math.abs(x)+Math.abs(z)>3||y==h+1&&(Math.abs(x)>1||Math.abs(z)>1))continue;
                var pos=p.offset(x,y,z);if(w.isEmptyBlock(pos))w.setBlock(pos,WILLOW_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE,Math.min(7,Math.abs(x)+Math.abs(z)+Math.max(0,y-h+1))),2);
            }
            return true;
        }
        private static boolean reishi(WorldGenLevel w,BlockPos p){
            for(int y=0;y<5;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                var log=p.offset(x,y,z);if(!w.getBlockState(log).is(BlockTags.LOGS))continue;
                for(var d:Direction.Plane.HORIZONTAL){var shelf=log.relative(d);var state=Blocks.SHELF_MUSHROOM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,d);
                    if(w.isEmptyBlock(shelf)&&state.canSurvive(w,shelf)){w.setBlock(shelf,state,2);return true;}}
            }
            return false;
        }
    }
}
