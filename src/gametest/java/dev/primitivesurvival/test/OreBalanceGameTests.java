package dev.primitivesurvival.test;

import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class OreBalanceGameTests {
    private static final String SALT="primitive_survival:halite_ore";
    private static void check(GameTestHelper h,boolean ok,String message){h.assertTrue(ok,Component.literal(message));}
    @GameTest public void saltRejectsAllWaterFormsOnEveryFaceIncludingChunkBoundaries(GameTestHelper h){
        var w=h.getLevel();var base=h.absolutePos(new BlockPos(1,3,1));
        var at=new BlockPos((base.getX()&~15)+15,base.getY(),(base.getZ()&~15)+15);
        var waterlogged=Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true);
        for(var d:Direction.values())for(var water:List.of(Blocks.WATER.defaultBlockState(),Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL,5),waterlogged)){
            for(var side:Direction.values())w.setBlock(at.relative(side),Blocks.STONE.defaultBlockState(),2);
            w.setBlock(at,Blocks.STONE.defaultBlockState(),2);w.setBlock(at.relative(d),water,2);
            check(h,!Geology.dryDeposit(SALT,w,at),"Salt rejects source/flowing/waterlogged water on "+d);
            check(h,Geology.dryDeposit("minecraft:diamond_ore",w,at),"Other minerals retain water-adjacent generation");
        }
        for(var side:Direction.values())w.setBlock(at.relative(side),Blocks.STONE.defaultBlockState(),2);
        w.setBlock(at,Blocks.WATER.defaultBlockState(),2);check(h,!Geology.dryDeposit(SALT,w,at),"Target water itself is excluded");
        w.setBlock(at,Blocks.STONE.defaultBlockState(),2);w.setBlock(at.north().east(),Blocks.WATER.defaultBlockState(),2);
        check(h,Geology.dryDeposit(SALT,w,at),"A diagonal pool with no shared face does not suppress dry salt");h.succeed();
    }
    @GameTest public void actualUndergroundAndSurfaceSaltPlacementSkipWaterButRetainDryNeighbors(GameTestHelper h){
        var w=h.getLevel();var salt=Geology.rules().stream().filter(r->r.id().equals(SALT)).findFirst().orElseThrow();
        BlockPos deep=null,surface=null;
        search:for(int cx=-16;cx<=16;cx++)for(int cz=-16;cz<=16;cz++)for(var v:GeologyPlan.regionDeposits(w.getSeed(),cx,cz,List.of(salt),0)){
            for(int i=0;i<32;i++){
                double t=i/31.0;int x=(int)Math.round(v.ax()+(v.bx()-v.ax())*t),z=(int)Math.round(v.az()+(v.bz()-v.az())*t),y=(int)v.ay();
                if(v.contains(x,y,z)&&GeologyPlan.oreHost(SALT,GeologyPlan.column(w.getSeed(),x,z,Volcanoes.settings()).at(y))){deep=new BlockPos(x,y,z);break search;}
            }
        }
        check(h,deep!=null,"Seeded salt fixture exists");
        // Choose a land exposure and put its top above the underground salt body, testing the other pass.
        search:for(int x=-2048;x<=2048;x+=16)for(int z=-2048;z<=2048;z+=16)for(var crop:GeologyPlan.outcrops(w.getSeed(),x,z,List.of(salt),0)){
            for(int y=104;y<=160;y++)if(GeologyPlan.oreHost(SALT,GeologyPlan.column(w.getSeed(),crop.x(),crop.z(),Volcanoes.settings()).at(y))){surface=new BlockPos(crop.x(),y,crop.z());break search;}
        }
        check(h,surface!=null,"Seeded salt outcrop fixture exists");
        for(var at:List.of(deep,surface)){
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int y=at.getY()-6;y<=at.getY()+1;y++)w.setBlock(new BlockPos(at.getX()+dx,y,at.getZ()+dz),y>at.getY()?Blocks.AIR.defaultBlockState():Blocks.STONE.defaultBlockState(),2);
            var water=at.east();w.setBlock(water,Blocks.WATER.defaultBlockState(),2);
            var feature=new Geology.GeologyFeature();feature.place(w,w.getChunkSource().getGenerator(),RandomSource.create(1),at);
            check(h,!w.getBlockState(at).is(Geology.ORES.get("halite_ore")),"Actual ore pass skips water-adjacent salt "+at);
            check(h,w.getBlockState(water).is(Blocks.WATER),"Generation does not delete the water");
            w.setBlock(water,Blocks.STONE.defaultBlockState(),2);w.setBlock(at,Blocks.STONE.defaultBlockState(),2);
            feature.place(w,w.getChunkSource().getGenerator(),RandomSource.create(1),at);
            check(h,w.getBlockState(at).is(Geology.ORES.get("halite_ore")),"The same dry natural host accepts salt "+at);
        }
        h.succeed();
    }
}
