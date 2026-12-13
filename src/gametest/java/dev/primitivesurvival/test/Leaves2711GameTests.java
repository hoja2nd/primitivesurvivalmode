package dev.primitivesurvival.test;

import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.block.*;

public final class Leaves2711GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static void forest(GameTestHelper h,BlockPos at,Block leaf,boolean slope){for(int x=0;x<=20;x++)for(int z=0;z<=8;z++){int rise=slope?x/4:0;for(int y=0;y<=rise;y++)h.getLevel().setBlock(at.offset(x,y,z),Blocks.STONE.defaultBlockState(),2);for(int y=rise+1;y<=rise+6;y++)h.getLevel().setBlock(at.offset(x,y,z),leaf.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),2);}}
    @GameTest public void allSupportedMountsResolveDenseLeafTargetsToRealGroundWhileStartingInsideLeaves(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,150,2));
        for(Block leaf:List.of(Blocks.OAK_LEAVES,Blocks.BIRCH_LEAVES,Pines.LEAVES,Yews.LEAVES)){
            forest(h,at,leaf,false);
            for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL)){
                var horse=(AbstractHorse)type.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(at.getX()+2,at.getY()+1,at.getZ()+4);horse.setOnGround(true);var target=at.offset(14,1,4);var path=horse.getNavigation().createPath(target,1);
                check(h,Foliage.touching(horse)&&path!=null&&path.canReach()&&path.getTarget().getY()==at.getY()+1&&path.getEndNode().y==at.getY()+1,"A mount inside each native/mod leaf canopy targets the real floor, never the leaf roof");check(h,Mounts.state(horse).safe(path),"The original dry-ground safety check accepts the actual leaf-filled route");horse.discard();
            }
        }h.succeed();
    }
    @GameTest public void solidHillsUnderLeavesStopAtTheGroundSurfaceRatherThanClimbingThroughTheCanopy(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,140,2));forest(h,at,Blocks.BIRCH_LEAVES,true);var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(at.getX()+2,at.getY()+1,at.getZ()+4);horse.setOnGround(true);var path=horse.getNavigation().createPath(at.offset(14,1,4),1);check(h,path!=null&&path.canReach()&&path.getTarget().getY()==at.getY()+4&&Mounts.state(horse).safe(path),"A real stepped stone slope remains reachable below the dense leaf roof");horse.discard();h.succeed();
    }
    @GameTest public void ignoringLeafDestinationsDoesNotPassThroughTrunksOrAcceptWaterUnderfoot(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,130,2));forest(h,at,Blocks.OAK_LEAVES,false);var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(at.getX()+2,at.getY()+1,at.getZ()+4);horse.setOnGround(true);var target=at.offset(14,1,4);
        for(int z=-3;z<=11;z++)for(int y=1;y<=9;y++)h.getLevel().setBlock(at.offset(8,y,z),Blocks.OAK_LOG.defaultBlockState(),2);var blocked=horse.getNavigation().createPath(target,1);check(h,blocked==null||!blocked.canReach(),"Actual solid trunks remain obstacles even when all surrounding leaves are traversable");
        for(int z=-3;z<=11;z++)for(int y=1;y<=9;y++)h.getLevel().setBlock(at.offset(8,y,z),y<=6?Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true):Blocks.AIR.defaultBlockState(),2);for(int x=8;x<=10;x++)for(int z=0;z<=8;z++)h.getLevel().setBlock(at.offset(x,0,z),Blocks.WATER.defaultBlockState(),2);var wet=horse.getNavigation().createPath(target,1);check(h,wet==null||!wet.canReach()||!Mounts.state(horse).safe(wet),"An actual water channel still cannot be selected as a safe taming gallop");horse.discard();h.succeed();
    }
}
