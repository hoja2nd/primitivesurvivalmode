package dev.primitivesurvival.test;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
public final class Trough2821GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void containedWaterUsesNativeFluidHeightAndEyesButNeverLavaOrOutsideTimber(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,2,2));var trough=LogTroughs.BY_LOG.get(Blocks.OAK_LOG);h.getLevel().setBlock(at,trough.defaultBlockState().setValue(LogTroughs.LEVEL,3),3);var bird=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("chicken")).create(h.getLevel(),EntitySpawnReason.COMMAND);bird.setPos(at.getX()+.5,at.getY()+3/16D,at.getZ()+.5);var fluid=new EntityFluidInteraction(Set.of(FluidTags.WATER));
        check(h,fluid.update(bird,true)&&fluid.isInFluid(FluidTags.WATER)&&fluid.getFluidHeight(FluidTags.WATER)>.6&&fluid.isEyeInFluid(FluidTags.WATER)&&!fluid.isInFluid(FluidTags.LAVA),"Contained water participates in native height/eye queries without lava or current");
        bird.setPos(at.getX()-.5,at.getY()+3/16D,at.getZ()+.5);fluid.update(bird,true);check(h,!fluid.isInFluid(FluidTags.WATER),"Timber and exterior are dry");h.getLevel().setBlock(at,trough.defaultBlockState(),3);bird.setPos(at.getX()+.5,at.getY()+3/16D,at.getZ()+.5);fluid.update(bird,true);check(h,!fluid.isInFluid(FluidTags.WATER)&&!fluid.isEyeInFluid(FluidTags.WATER),"Draining clears all contact immediately");check(h,h.getLevel().getFluidState(at).isEmpty(),"No flowing/source block can leak or duplicate water");h.succeed();
    }
    @GameTest public void allThreeLevelsAndBothAxesUseOnlyTheVisibleHollowWaterVolume(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,2,2));var block=LogTroughs.BY_LOG.get(Blocks.OAK_LOG);for(var axis:List.of(Direction.Axis.X,Direction.Axis.Z))for(int level=1;level<=3;level++)for(var part:LogTroughs.Part.values()){
            var state=block.defaultBlockState().setValue(LogTroughs.AXIS,axis).setValue(LogTroughs.LEVEL,level).setValue(LogTroughs.PART,part);var v=TroughWater.volume(state,at);check(h,Math.abs(v.maxY-at.getY()-(2+level*4)/16D)<1e-9&&v.minY==at.getY()+3/16D,"Physics top equals the exact visible water model at each level");check(h,axis==Direction.Axis.X?v.minZ==at.getZ()+.125&&v.maxZ==at.getZ()+.875:v.minX==at.getX()+.125&&v.maxX==at.getX()+.875,"Side walls are excluded in both orientations");
        }h.succeed();
    }
}
