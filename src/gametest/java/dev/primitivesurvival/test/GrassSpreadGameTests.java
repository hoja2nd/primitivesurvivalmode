package dev.primitivesurvival.test;

import dev.primitivesurvival.brewing.HerbPlants;
import java.lang.reflect.Proxy;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class GrassSpreadGameTests {
    private static void check(GameTestHelper h,boolean ok,String message){h.assertTrue(ok,Component.literal(message));}
    /** First three native attempts stay at the source; fourth selects its east dirt neighbor. */
    static RandomSource candidate(int roll){
        int[] draws={1,3,1,1,3,1,1,3,1,2,3,1,roll};int[] index={0};
        return (RandomSource)Proxy.newProxyInstance(RandomSource.class.getClassLoader(),new Class<?>[]{RandomSource.class},(p,m,args)->{
            if(!m.getName().equals("nextInt")||args.length!=1)throw new AssertionError("Unexpected native spread random call: "+m);
            return draws[index[0]++];
        });
    }
    private static BlockPos prepare(GameTestHelper h){
        var source=h.absolutePos(new BlockPos(2,3,2));
        for(int x=-1;x<=2;x++)for(int z=-1;z<=1;z++)for(int y=1;y<=5;y++)h.getLevel().setBlock(source.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
        // Local light keeps this fixture independent of time changes by other concurrent GameTests.
        h.getLevel().setBlock(source.above(2),Blocks.LIGHT.defaultBlockState(),2);
        h.getLevel().setBlock(source,Blocks.GRASS_BLOCK.defaultBlockState(),2);
        h.getLevel().setBlock(source.east(),Blocks.DIRT.defaultBlockState(),2);
        return source;
    }
    @GameTest(maxTicks=200) public void plantedCropsProtectDirtAtEveryEmmerStageAndAfterHarvestSpreadResumes(GameTestHelper h){
        var source=prepare(h);var dirt=source.east();
        // Native propagation needs light>=9; newly cleared blocks are lit asynchronously.
        h.startSequence().thenWaitUntil(()->check(h,h.getLevel().getBrightness(LightLayer.BLOCK,source.above())>=9,"Wait for native fixture lighting")).thenExecute(()->{
        var crops=new ArrayList<BlockState>();
        BuiltInRegistries.BLOCK.stream().filter(b->b.defaultBlockState().is(BlockTags.CROPS)).forEach(b->crops.add(b.defaultBlockState()));
        for(int age=0;age<=7;age++)crops.add(HerbPlants.CROP.defaultBlockState().setValue(CropBlock.AGE,age));
        for(var b:List.of(HerbPlants.WILD,HerbPlants.CHILI,HerbPlants.GINSENG,Blocks.PUMPKIN_STEM,Blocks.ATTACHED_PUMPKIN_STEM,Blocks.MELON_STEM,Blocks.ATTACHED_MELON_STEM,Blocks.SWEET_BERRY_BUSH))crops.add(b.defaultBlockState());
        for(var crop:crops){
            h.getLevel().setBlock(dirt,Blocks.DIRT.defaultBlockState(),2);h.getLevel().setBlock(dirt.above(),crop,2);
            for(int i=0;i<8;i++)Blocks.GRASS_BLOCK.defaultBlockState().randomTick(h.getLevel(),source,candidate(0));
            check(h,h.getLevel().getBlockState(dirt).is(Blocks.DIRT),"Planted crop protects ordinary dirt: "+crop);
            check(h,h.getLevel().getBlockState(dirt.above()).equals(crop),"Grass cannot destroy planted crop: "+crop);
        }
        h.getLevel().setBlock(dirt.above(),Blocks.AIR.defaultBlockState(),2);
        Blocks.GRASS_BLOCK.defaultBlockState().randomTick(h.getLevel(),source,candidate(0));
        check(h,h.getLevel().getBlockState(dirt).is(Blocks.GRASS_BLOCK),"Removing crop restores ordinary native grass spreading");}).thenSucceed();
    }
    @GameTest(maxTicks=200) public void grassSpreadsOneInFiveWithoutChangingDecayMyceliumOrWaterRules(GameTestHelper h){
        var source=prepare(h);var dirt=source.east();
        h.startSequence().thenWaitUntil(()->check(h,h.getLevel().getBrightness(LightLayer.BLOCK,source.above())>=9,"Wait for native fixture lighting")).thenExecute(()->{int converted=0;
        for(int roll=0;roll<5;roll++){
            h.getLevel().setBlock(dirt,Blocks.DIRT.defaultBlockState(),2);
            Blocks.GRASS_BLOCK.defaultBlockState().randomTick(h.getLevel(),source,candidate(roll));
            if(h.getLevel().getBlockState(dirt).is(Blocks.GRASS_BLOCK))converted++;
        }
        check(h,converted==1,"Exactly one of five native eligible grass conversion rolls succeeds");
        h.getLevel().setBlock(dirt,Blocks.DIRT.defaultBlockState(),2);h.getLevel().setBlock(dirt.above(),Blocks.WATER.defaultBlockState(),2);
        Blocks.GRASS_BLOCK.defaultBlockState().randomTick(h.getLevel(),source,candidate(0));
        check(h,h.getLevel().getBlockState(dirt).is(Blocks.DIRT),"Native water restriction is preserved");
        h.getLevel().setBlock(dirt.above(),Blocks.AIR.defaultBlockState(),2);h.getLevel().setBlock(source,Blocks.MYCELIUM.defaultBlockState(),2);
        Blocks.MYCELIUM.defaultBlockState().randomTick(h.getLevel(),source,candidate(4));
        check(h,h.getLevel().getBlockState(dirt).is(Blocks.MYCELIUM),"Mycelium propagation is unaffected by grass-only delay");
        h.getLevel().setBlock(source,Blocks.GRASS_BLOCK.defaultBlockState(),2);h.getLevel().setBlock(source.above(),Blocks.STONE.defaultBlockState(),2);
        Blocks.GRASS_BLOCK.defaultBlockState().randomTick(h.getLevel(),source,candidate(4));
        check(h,h.getLevel().getBlockState(source).is(Blocks.DIRT),"Covered grass still decays immediately under native rules");}).thenSucceed();
    }
}
