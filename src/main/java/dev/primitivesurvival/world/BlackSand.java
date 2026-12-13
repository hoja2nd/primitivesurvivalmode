package dev.primitivesurvival.world;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Recolors a small fraction of existing exposed coastal/river sand; never changes terrain shape. */
public record BlackSand(int cellRarity,int minimumRadius,int maximumRadius,int maximumDepth) implements Feature {
    private static final Identifier ID=Identifier.parse("primitive_survival:black_sand");
    public static final Block BLOCK=Registry.register(BuiltInRegistries.BLOCK,ID,new SandBlock(new ColorRGBA(0xff343840),BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.COLOR_BLACK).setId(ResourceKey.create(Registries.BLOCK,ID))));
    public static final Item ITEM=Registry.register(BuiltInRegistries.ITEM,ID,new BlockItem(BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,ID)).useBlockDescriptionPrefix()));
    // Legacy radius field names now control ribbon width, preserving existing datapacks.
    public static final MapCodec<BlackSand> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.intRange(1,128).fieldOf("cell_rarity").forGetter(BlackSand::cellRarity),
        Codec.intRange(1,4).fieldOf("minimum_radius").forGetter(BlackSand::minimumRadius),
        Codec.intRange(1,4).fieldOf("maximum_radius").forGetter(BlackSand::maximumRadius),
        Codec.intRange(1,3).fieldOf("maximum_depth").forGetter(BlackSand::maximumDepth)
    ).apply(i,BlackSand::new));
    public BlackSand {if(minimumRadius>maximumRadius)throw new IllegalArgumentException("Invalid black-sand ribbon width");}
    @Override public MapCodec<? extends Feature> codec(){return CODEC;}
    public static void initialize(){Registry.register(BuiltInRegistries.FEATURE_TYPE,ID,CODEC);BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),GenerationStep.Decoration.TOP_LAYER_MODIFICATION,ResourceKey.create(Registries.PLACED_FEATURE,ID));}
    public static boolean waterBiome(Holder<Biome> biome){return biome.is(BiomeTags.IS_BEACH)||biome.is(BiomeTags.IS_RIVER)||biome.is(BiomeTags.IS_OCEAN);}
    public static boolean habitat(WorldGenLevel world,BlockPos floor){
        var at=floor.atY(Math.max(floor.getY(),world.getSeaLevel()));if(waterBiome(world.getBiome(at)))return true;
        for(var d:Direction.Plane.HORIZONTAL)if(waterBiome(world.getBiome(at.relative(d,8))))return true;return false;
    }
    @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin){
        int x0=Math.floorDiv(origin.getX(),16)*16,z0=Math.floorDiv(origin.getZ(),16)*16;
        if(!BlackSandPlan.anyRegion(world.getSeed(),x0,z0,cellRarity))return false;
        boolean changed=false;
        for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++){
            if(!BlackSandPlan.region(world.getSeed(),x,z,cellRarity))continue;
            var at=new BlockPos(x,world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1,z);
            // An ice lid is counted as solid by the ocean-floor heightmap; retain it and use the bed below.
            if(world.getBlockState(at).is(BlockTags.ICE)||world.getBlockState(at).is(Blocks.SNOW_BLOCK)&&world.getBlockState(at.below()).is(BlockTags.ICE)){
                while(at.getY()>world.getMinY()&&(world.getBlockState(at).is(BlockTags.ICE)||world.getBlockState(at).is(Blocks.SNOW_BLOCK)||world.getFluidState(at).is(FluidTags.WATER)))at=at.below();
            }
            if(!world.getBlockState(at).is(Blocks.SAND)||!habitat(world,at))continue;
            if(!BlackSandPlan.ribbon(world.getSeed(),x,z,at.getY(),world.getSeaLevel(),minimumRadius,maximumRadius))continue;
            for(int depth=0;depth<maximumDepth;depth++){var p=at.below(depth);if(!world.getBlockState(p).is(Blocks.SAND))break;changed|=world.setBlock(p,BLOCK.defaultBlockState(),2);}
        }return changed;
    }
}
