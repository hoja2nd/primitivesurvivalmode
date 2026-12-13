package dev.primitivesurvival.test;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
public final class ResinBalanceGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    @GameTest public void realRandomTickRegrowthIsEightTimesSlowerAndRetainsOldMatureResin(GameTestHelper h){
        var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,220,2));w.setBlock(p.below(),Blocks.DIRT.defaultBlockState(),2);for(int y=0;y<4;y++)w.setBlock(p.above(y),Pines.LOG.defaultBlockState(),2);w.setBlock(p.above(4),Pines.LEAVES.defaultBlockState(),2);var actual=RandomSource.create(263);var old=RandomSource.create(263);int mature=0,oldStages=0;for(int i=0;i<4096;i++){w.getBlockState(p).randomTick(w,p,actual);if(w.getBlockState(p).getValue(Pines.PineLog.RESIN_LEVEL)==3){mature++;w.setBlock(p,Pines.LOG.defaultBlockState(),2);}if(old.nextInt(4)==0)oldStages++;}check(h,mature>20&&mature<70&&mature/(oldStages/3D)>.06&&mature/(oldStages/3D)<.2,"Actual loaded rooted logs regenerate at the new reduced rate: "+mature+" versus old "+oldStages/3D);w.setBlock(p,Pines.LOG.defaultBlockState().setValue(Pines.PineLog.RESIN_LEVEL,3),2);w.getBlockState(p).randomTick(w,p,actual);check(h,w.getBlockState(p).getValue(Pines.PineLog.RESIN_LEVEL)==3,"Existing mature resin is not erased by the balance change");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_RESIN_BALANCE nativeMature={} oldExpected={} trials=4096",mature,oldStages/3D);h.succeed();
    }
    @GameTest public void naturalDecorationIsSparseWhilePlantedTreesStartEmpty(GameTestHelper h){
        var w=h.getLevel();var origin=h.absolutePos(new BlockPos(4000,210,4000));var nativeRegion=(WorldGenLevel)java.lang.reflect.Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class<?>[]{WorldGenLevel.class},(proxy,method,args)->{try{return method.invoke(w,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}});var feature=new Pines.PineFeature();var random=RandomSource.create(26300);int full=0;
        for(int i=0;i<100;i++){var p=origin.offset((i%10)*8,0,(i/10)*8);w.setBlock(p.below(),Blocks.DIRT.defaultBlockState(),2);check(h,feature.place(nativeRegion,w.getChunkSource().getGenerator(),random,p),"Actual natural pine feature places an intact tree");for(int y=0;y<10;y++)if(w.getBlockState(p.above(y)).is(Pines.LOG)&&w.getBlockState(p.above(y)).getValue(Pines.PineLog.RESIN_LEVEL)==3)full++;}
        check(h,full>0&&full<35,"Natural eligible logs use5percent instead of35percent: "+full+" mature patches across100trees");var planted=origin.offset(96,0,0);w.setBlock(planted.below(),Blocks.DIRT.defaultBlockState(),2);check(h,feature.place(w,w.getChunkSource().getGenerator(),RandomSource.create(26300),planted),"Native planted pine grows");for(int y=0;y<10;y++)if(w.getBlockState(planted.above(y)).is(Pines.LOG))check(h,w.getBlockState(planted.above(y)).getValue(Pines.PineLog.RESIN_LEVEL)==0,"Sapling-grown logs start empty as before");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_NATURAL_RESIN trees=100 maturePatches={}",full);h.succeed();
    }
}
