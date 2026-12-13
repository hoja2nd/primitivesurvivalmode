package dev.primitivesurvival.test;

import dev.primitivesurvival.carcass.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class Floating282GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static CarcassEntity body(GameTestHelper h,String species,Vec3 at){var b=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.COMMAND);b.species(species);b.setPos(at);b.expires=h.getLevel().getGameTime()+12000;b.setItem(0,new ItemStack(Items.EMERALD,3));h.getLevel().addFreshEntity(b);return b;}
    @GameTest(maxTicks=300) public void submergedAnimalsAndNpcCorpsesRiseSettleAndResumeAfterNativeSave(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,100,1));for(int x=-2;x<=12;x+=7)for(int z=-2;z<=12;z+=7)h.getLevel().setChunkForced((at.getX()+x)>>4,(at.getZ()+z)>>4,true);for(var p:BlockPos.betweenClosed(at.offset(-2,-1,-2),at.offset(12,4,12)))h.getLevel().setBlock(p,(p.getY()==at.getY()-1?Blocks.STONE:Blocks.WATER).defaultBlockState(),2);
        // Space floating bodies apart now that water supports native physical pushing.
        var bodies=new ArrayList<CarcassEntity>();for(String species:List.of("minecraft:cow","minecraft:turtle","minecraft:dolphin","minecraft:bat","primitive_survival:tribesman","primitive_survival:neanderthal")){var b=body(h,species,new Vec3(at.getX()+1+(bodies.size()%3)*4,at.getY()+.2,at.getZ()+1+(bodies.size()/3)*5));b.setDeltaMovement(0,-.8,0);bodies.add(b);}long expiry=bodies.getFirst().expires;
        // Chunk activation can lag behind the fixture clock during a large test batch.
        h.startSequence().thenWaitUntil(()->check(h,bodies.stream().allMatch(b->b.tickCount>=35),"Wait for all six bodies to receive 35 actual entity ticks")).thenExecute(()->{
            // Waiting for the slowest activated chunk can leave another body already settled.
            for(var b:bodies){double surface=at.getY()+5-1D/9-b.getBoundingBox().getYsize()*.5;boolean settled=Math.abs(b.getY()-surface)<.3&&Math.abs(b.getDeltaMovement().y)<.13;check(h,b.getY()>at.getY()+.25&&(b.getDeltaMovement().y>0||settled),"A sinking corpse has risen or already settled after its actual water ticks: "+b.species()+" "+b.position()+" pool="+at+" age="+b.tickCount);}
            var old=bodies.getFirst();var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());old.saveWithoutId(out);var restored=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);restored.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));old.discard();h.getLevel().addFreshEntity(restored);bodies.set(0,restored);
        }).thenIdle(115).thenExecute(()->{
            for(var b:bodies){double draft=b.getBoundingBox().getYsize()*.5;check(h,Math.abs(b.getY()-(at.getY()+5-1D/9-draft))<.3&&Math.abs(b.getDeltaMovement().y)<.13,"All body shapes bob shallowly submerged at the actual surface, including a saved mid-rise corpse: "+b.species()+" "+b.position());check(h,b.expires==expiry&&b.getItem(0).is(Items.EMERALD)&&b.getItem(0).getCount()==3,"Floating preserves lifetime and loot");}h.succeed();
        });
    }
    @GameTest(maxTicks=180) public void floatingCorpseStillHitsSolidCeilingAndFallsWhenWaterDrains(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,110,2));for(var p:BlockPos.betweenClosed(at.offset(-3,-1,-3),at.offset(4,4,4)))h.getLevel().setBlock(p,(p.getY()==at.getY()-1||p.getY()==at.getY()+4?Blocks.STONE:Blocks.WATER).defaultBlockState(),2);
        var b=body(h,"minecraft:cow",Vec3.atBottomCenterOf(at));h.runAtTickTime(65,()->{check(h,b.getY()>at.getY()+2&&b.getBoundingBox().maxY<=at.getY()+4.001,"Buoyancy cannot push a corpse through a solid ceiling");for(var p:BlockPos.betweenClosed(at.offset(-3,0,-3),at.offset(4,3,4)))h.getLevel().setBlock(p,Blocks.AIR.defaultBlockState(),2);});
        h.runAtTickTime(130,()->{check(h,b.onGround()&&Math.abs(b.getY()-at.getY())<.01,"A drained pool restores original ground gravity and resting height");h.succeed();});
    }
}
