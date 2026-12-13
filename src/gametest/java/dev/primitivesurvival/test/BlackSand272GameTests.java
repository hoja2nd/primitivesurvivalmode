package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.*;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class BlackSand272GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static WorldGenLevel view(GameTestHelper h,Function<BlockPos,Holder<Biome>> biomes){return (WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class[]{WorldGenLevel.class},(p,m,args)->{
        if(m.getName().equals("getBiome"))return biomes.apply((BlockPos)args[0]);
        if(m.getName().equals("getHeight")&&args.length==3&&args[0]==Heightmap.Types.OCEAN_FLOOR_WG)return h.getLevel().getHeight(Heightmap.Types.OCEAN_FLOOR,(int)args[1],(int)args[2]);
        return m.invoke(h.getLevel(),args);
    });}
    private static BlockPos remote(GameTestHelper h){var p=h.absolutePos(new BlockPos(6000,140,6000));return new BlockPos(p.getX()>>4<<4,p.getY(),p.getZ()>>4<<4);}
    private static BlockPos featureSite(GameTestHelper h){
        var origin=remote(h);for(int cell=0;cell<128;cell++){var at=origin.east(cell*16);int dry=0,wet=0;for(int x=0;x<16;x++)for(int z=0;z<16;z++)if((x+z)%7!=0&&(x+z)%11!=0&&BlackSandPlan.selected(h.getLevel().getSeed(),at.getX()+x,at.getZ()+z,at.getY(),h.getLevel().getSeaLevel(),1,4,4)){if(z%2==0)wet++;else dry++;}if(dry>6&&wet>6)return at;}throw new AssertionError("No isolated fixture ribbon");
    }
    @GameTest public void actualFeatureChangesOnlyExistingSandInBeachRiverAndOceanBeds(GameTestHelper h){
        var at=featureSite(h);var registry=h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);var feature=new BlackSand(1,4,4,2);
        for(var key:List.of(Biomes.BEACH,Biomes.RIVER,Biomes.OCEAN,Biomes.FROZEN_RIVER,Biomes.DESERT)){
            var biome=registry.getOrThrow(key);boolean frozen=key.equals(Biomes.FROZEN_RIVER);int sand=0;
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                var top=at.offset(x,0,z);for(int y=-3;y<=4;y++)h.getLevel().setBlock(top.above(y),Blocks.AIR.defaultBlockState(),2);
                h.getLevel().setBlock(top.below(3),Blocks.STONE.defaultBlockState(),2);for(int d=0;d<=2;d++)h.getLevel().setBlock(top.below(d),Blocks.SAND.defaultBlockState(),2);
                if((x+z)%7==0)h.getLevel().setBlock(top,Blocks.RED_SAND.defaultBlockState(),2);else if((x+z)%11==0)h.getLevel().setBlock(top,Blocks.GRAVEL.defaultBlockState(),2);else sand++;
                if(z%2==0||frozen){h.getLevel().setBlock(top.above(),Blocks.WATER.defaultBlockState(),2);h.getLevel().setBlock(top.above(2),Blocks.WATER.defaultBlockState(),2);if(frozen)h.getLevel().setBlock(top.above(3),Blocks.ICE.defaultBlockState(),2);}
            }
            var w=view(h,p->biome);boolean placed=feature.place(w,h.getLevel().getChunkSource().getGenerator(),RandomSource.create(42),at);int black=0,dry=0,wet=0;
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                var top=at.offset(x,0,z);var state=h.getLevel().getBlockState(top);
                if((x+z)%7==0)check(h,state.is(Blocks.RED_SAND),"Generation must never replace red sand");else if((x+z)%11==0)check(h,state.is(Blocks.GRAVEL),"Generation keeps gravel unchanged");
                if(state.is(BlackSand.BLOCK)){black++;if(z%2==0||frozen)wet++;else dry++;check(h,h.getLevel().getBlockState(top.below()).is(BlackSand.BLOCK),"The configured two-block layer uses only existing sand");}
                check(h,h.getLevel().getBlockState(top.below(2)).is(Blocks.SAND)&&h.getLevel().getBlockState(top.below(3)).is(Blocks.STONE),"Deeper sand and stone preserve their original blocks");
                if(z%2==0||frozen)check(h,h.getLevel().getBlockState(top.above()).is(Blocks.WATER)&&h.getLevel().getBlockState(top.above(2)).is(Blocks.WATER),"Water depth and surface are preserved");
                if(frozen)check(h,h.getLevel().getBlockState(top.above(3)).is(Blocks.ICE),"Frozen river keeps its lid while the bed is processed");
            }
            if(key.equals(Biomes.DESERT))check(h,!placed&&black==0,"Dry inland desert sand is never selected");else check(h,placed&&black>0&&black<sand&&(frozen||dry>0&&wet>0),"Actual biome-filtered feature reaches dry banks and submerged beds: "+key+" black="+black);
        }h.succeed();
    }
    @GameTest public void adjacentLandBankAndDeepOceanUseTheirSurfaceWaterHabitat(GameTestHelper h){
        var at=remote(h);var r=h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);var river=r.getOrThrow(Biomes.RIVER);var plains=r.getOrThrow(Biomes.PLAINS);
        var w=view(h,p->p.getX()>=at.getX()+16?river:plains);check(h,BlackSand.habitat(w,at.offset(8,0,0))&&!BlackSand.habitat(w,at),"A bank just outside the river biome is included, unrelated inland sand is excluded");
        check(h,BlackSand.waterBiome(r.getOrThrow(Biomes.DEEP_OCEAN))&&BlackSand.waterBiome(r.getOrThrow(Biomes.SNOWY_BEACH)),"Deep ocean and snowy coastline tags are eligible");h.succeed();
    }
    @GameTest(maxTicks=70) public void nativeSandPhysicsDropsTagsAndPlacementStayIntact(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at,Blocks.STONE.defaultBlockState(),2);h.getLevel().setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);h.getLevel().setBlock(at.above(2),Blocks.AIR.defaultBlockState(),2);h.getLevel().setBlock(at.above(3),BlackSand.BLOCK.defaultBlockState(),3);
        var state=BlackSand.BLOCK.defaultBlockState();check(h,BlackSand.BLOCK instanceof SandBlock&&state.getDestroySpeed(h.getLevel(),at)==Blocks.SAND.defaultBlockState().getDestroySpeed(h.getLevel(),at),"Actual native sand class and mining hardness");
        check(h,state.is(BlockTags.SAND)&&state.is(BlockTags.MINEABLE_WITH_SHOVEL)&&new ItemStack(BlackSand.ITEM).is(ItemTags.SAND),"Native sand and shovel tags include the block/item");check(h,BlackSand.BLOCK.getDescriptionId().equals("block.primitive_survival.black_sand"),"Copied native properties keep the new block's name");
        var drops=Block.getDrops(state,h.getLevel(),at,null);check(h,drops.size()==1&&drops.getFirst().is(BlackSand.ITEM)&&drops.getFirst().getCount()==1,"Mining returns one black sand rather than an inherited ordinary sand loot table");
        var pouch=new MaterialPouch();check(h,MaterialPouch.insert(pouch,new ItemStack(BlackSand.ITEM))&&MaterialPouch.insert(pouch,new ItemStack(ModItems.HEMATITE_POWDER))&&pouch.getItem(0).is(BlackSand.ITEM)&&pouch.getItem(1).is(ModItems.HEMATITE_POWDER),"Both new materials actually enter the pouch");
        check(h,RecipeCatalog.resolve("primitive_survival:glass_batch",RecipeCatalog.all().get("primitive_survival:glass_batch"),true).materials().getFirst().items().contains("primitive_survival:black_sand"),"Existing glass batch also accepts its new native sand variant");
        h.runAfterDelay(30,()->{check(h,h.getLevel().getBlockState(at.above()).is(BlackSand.BLOCK)&&h.getLevel().isEmptyBlock(at.above(3)),"The actual falling entity settles as black sand on its support");h.succeed();});
    }
    @GameTest public void hematitePowderSmeltsExactlyLikeIronSandInBothHearths(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);String recipe="primitive_survival:hearth/primitive_survival/hematite_powder_smelting";
        check(h,RecipeKnowledge.known(p).contains(recipe)&&RecipeCatalog.all().containsKey(recipe),"New powder smelting is automatically known in the recipe book");
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE})for(var input:List.of(ModItems.IRON_SAND,ModItems.HEMATITE_POWDER)){
            var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.setItem(4,new ItemStack(input));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL));
            for(int tick=0;tick<199;tick++)FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);check(h,be.getItem(9).isEmpty(),"No early result for either iron source");FacilityBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);check(h,be.getItem(4).isEmpty()&&be.getItem(9).is(ModItems.IRON_PIECE)&&be.getItem(9).getCount()==1,"One input and200ticks produce the same iron fragment in either hearth");
        }h.succeed();
    }
    @GameTest public void lastRedSandActuallyDropsHematiteAndNeverIronSand(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);h.getLevel().setBlock(at,Blocks.WATER.defaultBlockState(),2);p.setPos(at.getX()+.5,at.getY()+.1,at.getZ()+.5);p.baseTick();p.baseTick();
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.SAND_SEPARATOR));MaterialPouch.get(p).setItem(0,new ItemStack(Items.RED_SAND));long seed=0;var r=RandomSource.create(0);for(;seed<100000;seed++){r.setSeed(seed);if(r.nextDouble()<.05)break;}
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.OFF_HAND);PanningRevisionGameTests.useTicks(p,39);p.getRandom().setSeed(seed);PanningRevisionGameTests.useTicks(p,1);
        var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3));check(h,MaterialPouch.get(p).getItem(0).isEmpty()&&p.getOffhandItem().getDamageValue()==1&&drops.stream().anyMatch(e->e.getItem().is(ModItems.HEMATITE_POWDER))&&drops.stream().noneMatch(e->e.getItem().is(ModItems.IRON_SAND)),"Actual last red unit is consumed and drops the new powder once, never iron sand");h.succeed();
    }
}
