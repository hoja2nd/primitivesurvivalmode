package dev.primitivesurvival.tobacco;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class TobaccoPlants {
    public static final Crop CROP=Registry.register(BuiltInRegistries.BLOCK,Tobacco.id("tobacco_crop"),new Crop(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT).setId(ResourceKey.create(Registries.BLOCK,Tobacco.id("tobacco_crop")))));
    public static final Item SEEDS=Registry.register(BuiltInRegistries.ITEM,Tobacco.id("tobacco_seeds"),new BlockItem(CROP,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Tobacco.id("tobacco_seeds")))));
    public static final class Crop extends CropBlock {
        Crop(BlockBehaviour.Properties p){super(p);}
        @Override protected ItemLike getBaseSeedId(){return SEEDS;}
        @Override protected boolean mayPlaceOn(BlockState s,BlockGetter w,BlockPos p){return s.is(Blocks.FARMLAND)||s.is(Blocks.DIRT)||s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.COARSE_DIRT);}
        @Override protected boolean canSurvive(BlockState state,LevelReader world,BlockPos pos){
            // FEATURES runs before LIGHT. Its uninitialized skylight is not actual shade.
            if(world instanceof net.minecraft.server.level.WorldGenRegion)return mayPlaceOn(world.getBlockState(pos.below()),world,pos.below());
            return super.canSurvive(state,world,pos);
        }
    }
    public static void initialize(){
        Registry.register(BuiltInRegistries.FEATURE_TYPE,Tobacco.id("wild_tobacco"),Wild.CODEC);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(net.minecraft.world.level.biome.Biomes.DESERT,net.minecraft.world.level.biome.Biomes.SAVANNA,net.minecraft.world.level.biome.Biomes.SAVANNA_PLATEAU,net.minecraft.world.level.biome.Biomes.BADLANDS,net.minecraft.world.level.biome.Biomes.WOODED_BADLANDS),GenerationStep.Decoration.VEGETAL_DECORATION,ResourceKey.create(Registries.PLACED_FEATURE,Tobacco.id("wild_tobacco")));
    }
    public static final class Wild implements Feature {
        public static final MapCodec<Wild> CODEC=MapCodec.unit(new Wild());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel w,ChunkGenerator g,RandomSource r,BlockPos origin){
            if(r.nextInt(dev.primitivesurvival.brewing.BrewingData.data().getAsJsonObject("habitats").getAsJsonObject("emmer").get("rarity").getAsInt())!=0)return false;
            var at=w.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,origin);var old=w.getBlockState(at);
            boolean grass=old.is(Blocks.SHORT_GRASS)||old.is(Blocks.TALL_GRASS)||old.is(Blocks.FERN)||old.is(Blocks.LARGE_FERN)||old.is(Blocks.DEAD_BUSH);
            var soil=w.getBlockState(at.below());
            if(!old.isAir()&&!grass||!w.getFluidState(at).isEmpty()||!soil.is(Blocks.DIRT)&&!soil.is(Blocks.GRASS_BLOCK)&&!soil.is(Blocks.COARSE_DIRT))return false;
            var state=CROP.defaultBlockState().setValue(CropBlock.AGE,7);if(!state.canSurvive(w,at))return false;
            if(old.getBlock() instanceof DoublePlantBlock&&w.getBlockState(at.above()).is(old.getBlock()))w.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);
            w.setBlock(at,state,2);return true;
        }
    }
}
