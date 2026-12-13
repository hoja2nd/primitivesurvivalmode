package dev.primitivesurvival.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A shallow mineral coating on existing high rocky mountains; never adds or carves terrain. */
public record HighlandObsidian(int minimumY,double patchChance,int maximumDepth,double minimumRockFraction) implements Feature {
    public static final MapCodec<HighlandObsidian> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.intRange(100,240).fieldOf("minimum_y").forGetter(HighlandObsidian::minimumY),
        Codec.doubleRange(0,1).fieldOf("patch_chance").forGetter(HighlandObsidian::patchChance),
        Codec.intRange(1,3).fieldOf("maximum_depth").forGetter(HighlandObsidian::maximumDepth),
        Codec.doubleRange(.25,1).fieldOf("minimum_rock_fraction").forGetter(HighlandObsidian::minimumRockFraction)
    ).apply(i,HighlandObsidian::new));
    @Override public MapCodec<? extends Feature> codec(){return CODEC;}
    public static void initialize(){
        var id=Identifier.parse("primitive_survival:highland_obsidian");
        Registry.register(BuiltInRegistries.FEATURE_TYPE,id,CODEC);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),GenerationStep.Decoration.TOP_LAYER_MODIFICATION,ResourceKey.create(Registries.PLACED_FEATURE,id));
    }
    public static boolean mountain(Holder<Biome> biome){return biome.is(BiomeTags.IS_MOUNTAIN)||biome.is(Biomes.WINDSWEPT_HILLS)||biome.is(Biomes.WINDSWEPT_GRAVELLY_HILLS);}
    @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin){
        if(dev.primitivesurvival.world.earth.EarthWorld.projection(generator)!=null)return false;
        int x0=Math.floorDiv(origin.getX(),16)*16,z0=Math.floorDiv(origin.getZ(),16)*16;
        var patches=HighlandObsidianPlan.patches(world.getSeed(),x0,z0,patchChance);
        if(patches.isEmpty())return false;
        var obsidian=Geology.ROCKS.get("obsidian").defaultBlockState();boolean changed=false;
        for(var patch:patches)for(int x=Math.max(x0,patch.x()-patch.radiusX());x<=Math.min(x0+15,patch.x()+patch.radiusX());x++)
            for(int z=Math.max(z0,patch.z()-patch.radiusZ());z<=Math.min(z0+15,patch.z()+patch.radiusZ());z++){
                if(!patch.contains(x,z))continue;
                var surface=Volcanoes.surface(world,x,z);
                // Keep snow cover intact. Only the existing rock below a thin snow cap may change.
                for(int snow=0;snow<3&&world.getBlockState(surface).is(Blocks.SNOW_BLOCK);snow++)surface=surface.below();
                if(surface.getY()<minimumY||!Geology.host(world.getBlockState(surface))||!mountain(world.getBiome(surface)))continue;
                if(!HighlandObsidianPlan.eligible(surface.getY(),Volcanoes.exposure(world,x,z),true,minimumY,minimumRockFraction))continue;
                int depth=HighlandObsidianPlan.depth(patch,x,z,maximumDepth);
                for(int n=0;n<depth;n++){
                    var at=surface.below(n);if(at.getY()<minimumY||!Geology.host(world.getBlockState(at)))break;
                    boolean placed=world.setBlock(at,obsidian,2);changed|=placed;
                }
                // Existing loose rock fragments should agree with the new exposed parent rock.
                var above=surface.above();for(int rock=0;rock<=GeologyPlan.STONE;rock++)if(world.getBlockState(above).is(SurfaceResources.pebble(rock))){world.setBlock(above,SurfaceResources.oriented(SurfaceResources.OBSIDIAN,above,world.getSeed()),2);break;}
            }
        return changed;
    }
}
