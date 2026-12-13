package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Crowding287GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    @GameTest(maxTicks=300) public void opposingNativeRoutesWaitBeforePassingAndRecoverNormalPushing(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(0,220,0));var pair=Crowding287Cases.pair(h.getLevel(),at,.9);var a=pair[0];var b=pair[1];boolean[] entered={false};long[] first={-1};
        h.onEachTick(()->{if(h.getTick()%20==0&&h.getTick()<180)PrimitiveSurvival.LOGGER.info("CROWD287_TRACE t={} a={} pathA={} wantedA={} b={} pathB={} wantedB={} passA={} passB={}",h.getTick(),a.getX()-at.getX(),a.getNavigation().getPath(),a.getMoveControl().getWantedX()-at.getX(),b.getX()-at.getX(),b.getNavigation().getPath(),b.getMoveControl().getWantedX()-at.getX(),a.crowdPassWith(),b.crowdPassWith());if(TribeCrowding.passing(a,b)){entered[0]=true;if(first[0]<0)first[0]=h.getTick();check(h,h.getTick()>=TribeCrowding.WAIT_TICKS,"No collision release before the wait");}check(h,!a.noPhysics&&!b.noPhysics,"Never enable world noclip");});
        h.runAtTickTime(290,()->{check(h,entered[0],"Native opposing normal camp paths genuinely reached the delayed pair release");check(h,a.getX()>at.getX()+8&&b.getX()<at.getX()+3.5,"Both native walkers passed each other and continued toward their own goals: "+a.position()+" / "+b.position());check(h,!TribeCrowding.passing(a,b),"Separated actors restore collision");a.setPos(at.getX()+7,at.getY()+1,at.getZ()+1.5);b.setPos(at.getX()+7.3,at.getY()+1,at.getZ()+1.5);a.setDeltaMovement(Vec3.ZERO);b.setDeltaMovement(Vec3.ZERO);a.push(b);check(h,a.getDeltaMovement().horizontalDistanceSqr()>0&&b.getDeltaMovement().horizontalDistanceSqr()>0,"Actual native pushing is restored after the episode");PrimitiveSurvival.LOGGER.info("CROWD287_NATIVE_PAIR firstPassTick={} finalA={} finalB={}",first[0],a.position(),b.position());a.discard();b.discard();h.succeed();});
    }
    @GameTest(maxTicks=120) public void idleActorsNeverBecomeIntangible(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(0,240,0));Crowding287Cases.lane(h.getLevel(),at);var id=UUID.randomUUID();var a=Crowding287Cases.npc(h.getLevel(),id,at.getX()+4.5,at.getY()+1,at.getZ()+1.5);var b=Crowding287Cases.npc(h.getLevel(),id,at.getX()+4.8,at.getY()+1,at.getZ()+1.5);
        a.setNoAi(true);b.setNoAi(true);h.onEachTick(()->check(h,!TribeCrowding.passing(a,b),"Idle/NoAI pair never enters crowd passing"));h.runAtTickTime(100,()->{a.discard();b.discard();h.succeed();});
    }
    @GameTest(maxTicks=260) public void slowNativeWalkersAlsoPassBeforeTheBoundedWindowExpires(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(0,200,0));var pair=Crowding287Cases.pair(h.getLevel(),at,.25);long[] first={-1};
        h.onEachTick(()->{if(TribeCrowding.passing(pair[0],pair[1])&&first[0]<0)first[0]=h.getTick();});
        h.runAtTickTime(240,()->{check(h,first[0]>=TribeCrowding.WAIT_TICKS,"Slow traffic observes the same initial wait");check(h,pair[0].getX()>pair[1].getX()+.6&&!TribeCrowding.passing(pair[0],pair[1]),"Native quarter-speed walkers get past one another and restore pushing: "+pair[0].position()+" / "+pair[1].position());pair[0].discard();pair[1].discard();h.succeed();});
    }
    @GameTest(maxTicks=180) public void realWallObstructionAndForeignCampNeverReleasePushing(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(0,260,0));var p=Crowding287Cases.pair(h.getLevel(),at,.25);p[1].configure(UUID.randomUUID(),"woodland",p[1].blockPosition(),false);for(int y=1;y<=3;y++)h.getLevel().setBlock(at.offset(5,y,1),Blocks.STONE.defaultBlockState(),3);
        h.onEachTick(()->{check(h,!TribeCrowding.passing(p[0],p[1]),"Foreign camp or a real solid wall never permits this pair");check(h,p[0].getBoundingBox().maxX<=at.getX()+5.001,"Native wall collision is never bypassed");});h.runAtTickTime(150,()->{p[0].discard();p[1].discard();h.succeed();});
    }
    @GameTest(maxTicks=120) public void activePairDoesNotSuppressOtherEntitiesOrPhysicalKnockback(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(0,280,0));var p=Crowding287Cases.pair(h.getLevel(),at,.25);boolean[] checked={false};
        h.onEachTick(()->{if(checked[0]||!TribeCrowding.passing(p[0],p[1]))return;checked[0]=true;
            var other=Crowding287Cases.npc(h.getLevel(),UUID.randomUUID(),p[0].getX()+.3,p[0].getY(),p[0].getZ());other.setNoAi(true);p[0].setDeltaMovement(Vec3.ZERO);other.setDeltaMovement(Vec3.ZERO);p[0].push(other);check(h,p[0].getDeltaMovement().horizontalDistanceSqr()>0&&!TribeCrowding.passing(p[0],other),"Unrelated NPC keeps actual normal collision");
            p[0].setDeltaMovement(Vec3.ZERO);p[0].push(.3,.1,0);check(h,p[0].getDeltaMovement().x==.3&&p[0].getDeltaMovement().y==.1,"Explicit physical knockback remains active");p[0].setNoAi(true);other.discard();
        });h.runAtTickTime(110,()->{check(h,checked[0],"Test observed a real active passing episode");check(h,p[0].crowdPassWith()<0,"Stopping movement/AI immediately clears the episode");p[0].discard();p[1].discard();h.succeed();});
    }
}
