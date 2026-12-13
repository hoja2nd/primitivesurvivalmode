package dev.primitivesurvival.test;

import dev.primitivesurvival.tobacco.TobaccoPlants;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public final class Tobacco2848GameTests {
    @GameTest(maxTicks=60) public void liveTobaccoKeepsNativeLightAndSoilRequirementsAfterGeneration(GameTestHelper h){
        var w=h.getLevel();var dark=h.absolutePos(new BlockPos(4,150,4));
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=-1;y<=3;y++)w.setBlock(dark.offset(x,y,z),(Math.abs(x)==3||Math.abs(z)==3||y==-1||y==3?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);
        w.setBlock(dark.below(),Blocks.DIRT.defaultBlockState(),2);var sunny=dark.above(5);w.setBlock(sunny.below(),Blocks.GRASS_BLOCK.defaultBlockState(),2);
        h.runAfterDelay(12,()->{var crop=TobaccoPlants.CROP.defaultBlockState();h.assertTrue(w.getRawBrightness(dark,0)<8&&!crop.canSurvive(w,dark),"Live cave darkness is still rejected; only the world-generation region bypasses uninitialized light");h.assertTrue(crop.canSurvive(w,sunny),"Lit native grass remains suitable");w.setBlock(sunny.below(),Blocks.SAND.defaultBlockState(),3);h.assertTrue(!crop.canSurvive(w,sunny),"Sand remains unsuitable after the generation fix");h.succeed();});
    }
}
