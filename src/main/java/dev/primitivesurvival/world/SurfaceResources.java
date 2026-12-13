package dev.primitivesurvival.world;

import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.ModItems;
import net.fabricmc.fabric.api.biome.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class SurfaceResources {
    /** Independent draw: keep the terrain/decorators' existing random sequence and resource counts. */
    public static net.minecraft.world.level.block.state.BlockState oriented(Block block,BlockPos pos,long seed){return block.defaultBlockState().setValue(PebbleBlock.ROTATION,RandomSource.create(seed^net.minecraft.util.Mth.getSeed(pos)).nextInt(8));}
    public static final Block CHERT = add("chert_pebbles", ModItems.CHERT_PEBBLE);
    public static final Block GRANITE = add("granite_pebbles", ModItems.GRANITE_PEBBLE);
    public static final Block QUARTZITE = add("quartzite_pebbles", ModItems.QUARTZITE_PEBBLE);
    public static final Block STONE=add("stone_pebbles",ModItems.STONE_PEBBLE),SHALE=add("shale_pebbles",ModItems.SHALE_PEBBLE),HORNFELS=add("hornfels_pebbles",ModItems.HORNFELS_PEBBLE),BASALT=add("basalt_pebbles",ModItems.BASALT_PEBBLE),LIMESTONE=add("limestone_pebbles",ModItems.LIMESTONE_PEBBLE),SANDSTONE=add("sandstone_pebbles",ModItems.SANDSTONE_PEBBLE),OBSIDIAN=add("obsidian_pebbles",ModItems.OBSIDIAN_PEBBLE);
    public static Block pebble(int rock){return switch(rock){case GeologyPlan.CHERT->CHERT;case GeologyPlan.SHALE->SHALE;case GeologyPlan.HORNFELS->HORNFELS;case GeologyPlan.OBSIDIAN->OBSIDIAN;case GeologyPlan.QUARTZITE->QUARTZITE;case GeologyPlan.GRANITE->GRANITE;case GeologyPlan.BASALT->BASALT;case GeologyPlan.LIMESTONE->LIMESTONE;case GeologyPlan.SANDSTONE->SANDSTONE;default->STONE;};}
    public static final Block SMALL_BRANCH = plant("small_branches", ModItems.SMALL_BRANCH, 1, SurfaceBranchSpacing.SMALL_SHAPE);
    public static final Block MEDIUM_BRANCH = plant("medium_branches", ModItems.BRANCH, 1, SurfaceBranchSpacing.MEDIUM_SHAPE);
    public static final Block LARGE_BRANCH = plant("large_branches", ModItems.THICK_BRANCH, 1, SurfaceBranchSpacing.LARGE_SHAPE);
    public static final Block DRY_PLANT = plant("dry_plant", ModItems.PLANT_FIBER, 2, Block.box(2, 0, 2, 14, 12, 14));
    private static Block plant(String name, Item item, int count, net.minecraft.world.phys.shapes.VoxelShape shape) {
        var id = Identifier.parse("primitive_survival:" + name);
        return Registry.register(BuiltInRegistries.BLOCK, id, new PebbleBlock(item, count, shape,
            BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)).strength(0).noCollision().noOcclusion().randomTicks().sound(SoundType.GRASS)));
    }
    private static Block add(String name, Item item) {
        var id = Identifier.parse("primitive_survival:" + name);
        return Registry.register(BuiltInRegistries.BLOCK, id, new PebbleBlock(item,
            BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)).strength(0.05F).noCollision().noOcclusion().sound(SoundType.STONE)));
    }
    public static void initialize() {
        SurfaceBranchSpacing.initialize();
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.parse("primitive_survival:surface_pebbles"), SurfaceFeature.CODEC);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.VEGETAL_DECORATION,
            ResourceKey.create(Registries.PLACED_FEATURE, Identifier.parse("primitive_survival:surface_pebbles")));
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.parse("primitive_survival:surface_branches"), BranchFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.parse("primitive_survival:dry_plants"), DryPlantFeature.CODEC);
        for (String name : new String[]{"surface_branches", "dry_plants"})
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, Identifier.parse("primitive_survival:" + name)));
    }
    private static BlockPos ground(WorldGenLevel level, BlockPos origin) {
        BlockPos pos = origin;
        // Walk through foliage to litter on the forest floor, without replacing trees.
        for (int i = 0; i < 24 && (level.isEmptyBlock(pos.below()) || level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.LEAVES)); i++) pos = pos.below();
        return pos;
    }
    public static final class BranchFeature implements Feature {
        public static final MapCodec<BranchFeature> CODEC = MapCodec.unit(new BranchFeature());
        @Override public MapCodec<? extends Feature> codec() { return CODEC; }
        @Override public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
            var pos = ground(level, origin);
            var soil = level.getBlockState(pos.below());
            if (!level.isEmptyBlock(pos) || !(soil.is(net.minecraft.tags.BlockTags.DIRT) || soil.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) ||
                soil.is(net.minecraft.world.level.block.Blocks.PODZOL) || soil.is(net.minecraft.world.level.block.Blocks.MYCELIUM))) return false;
            Block branch = switch (random.nextInt(6)) { case 0 -> LARGE_BRANCH; case 1, 2 -> MEDIUM_BRANCH; default -> SMALL_BRANCH; };
            if (!branch.defaultBlockState().canSurvive(level, pos)) return false;
            var preferred = oriented(branch, pos, level.getSeed());
            var clear = SurfaceBranchSpacing.clearRotation(level, pos, preferred, pos);
            return clear != null && level.setBlock(pos, clear, Block.UPDATE_CLIENTS);
        }
    }
    public static final class DryPlantFeature implements Feature {
        public static final MapCodec<DryPlantFeature> CODEC = MapCodec.unit(new DryPlantFeature());
        @Override public MapCodec<? extends Feature> codec() { return CODEC; }
        @Override public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
            var pos = ground(level, origin);
            if (!level.isEmptyBlock(pos) || !DRY_PLANT.defaultBlockState().canSurvive(level, pos)) return false;
            level.setBlock(pos, DRY_PLANT.defaultBlockState(), 2); return true;
        }
    }
    public static final class SurfaceFeature implements Feature {
        public static final SurfaceFeature INSTANCE = new SurfaceFeature();
        public static final MapCodec<SurfaceFeature> CODEC = MapCodec.unit(INSTANCE);
        @Override public MapCodec<? extends Feature> codec() { return CODEC; }
        @Override public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
            // Decoration only: never carve, alter terrain noise or replace underground material.
            origin=ground(level,origin);
            if (!level.isEmptyBlock(origin) || !CHERT.defaultBlockState().canSurvive(level, origin)) return false;
            int x=origin.getX(),z=origin.getZ();
            // River gravel can originate upstream; ordinary ground uses its own underlying geology.
            if(level.getBiome(origin).is(net.minecraft.tags.BiomeTags.IS_RIVER)&&random.nextInt(3)==0){x+=random.nextInt(513)-256;z+=random.nextInt(513)-256;}
            var column=Geology.column(level,generator,x,z);int type=column.at(origin.getY()-5);
            if(x==origin.getX()&&z==origin.getZ())for(int depth=1;depth<=6;depth++){
                var observed=level.getBlockState(origin.below(depth)).getBlock();
                if(observed==net.minecraft.world.level.block.Blocks.STONE){type=GeologyPlan.STONE;break;}
                int found=-1;for(int i=0;i<GeologyPlan.STONE;i++)if(observed==Geology.rock(i)){found=i;break;}
                if(found>=0){type=found;break;}
            }
            // Weathering exposes resistant granite from shallow buried intrusions through thin regolith.
            if(type==GeologyPlan.STONE)for(int depth=13;depth<=37;depth+=8)
                if(column.at(origin.getY()-depth)==GeologyPlan.GRANITE){type=GeologyPlan.GRANITE;break;}
            // Resistant flint fragments concentrate in weathered regolith; most stones still match local bedrock.
            Block block=(type==GeologyPlan.LIMESTONE&&random.nextInt(3)==0)||random.nextInt(6)==0?CHERT:pebble(type);
            // A few transported hard fragments keep soft sedimentary provinces usable at the stone-age start.
            if((type==GeologyPlan.SHALE||type==GeologyPlan.LIMESTONE||type==GeologyPlan.SANDSTONE||type==GeologyPlan.CHERT||type==GeologyPlan.OBSIDIAN)&&random.nextInt(12)==0)block=STONE;
            var preferred = oriented(block, origin, level.getSeed());
            var clear = SurfaceBranchSpacing.clearRotation(level, origin, preferred, origin);
            return clear != null && level.setBlock(origin, clear, Block.UPDATE_CLIENTS);
        }
    }
}
