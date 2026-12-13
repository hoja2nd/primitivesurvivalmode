package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class Pen2824GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    public static PenNavigation.Pen pen(net.minecraft.server.level.ServerLevel w,BlockPos centre,Direction out){var id=UUID.randomUUID();var ledger=CampLedger.get(w);ledger.ensure(id,w,centre.relative(out,-15),"woodland");ledger.sites(id,new CampSites(6,24,5,Map.of("pen",List.of(centre),"pen_gate",List.of(centre.relative(out,5))),Map.of(),CampSites.Raid.EMPTY));for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)w.setBlock(centre.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);w.setBlock(centre.relative(out,5),Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING,out),3);return PenNavigation.pen(id,ledger.get(id));}
    public static TribeNpc npc(net.minecraft.server.level.ServerLevel w,PenNavigation.Pen pen,Vec3 at){var n=Tribes.TYPES.get("tribesman").create(w,EntitySpawnReason.COMMAND);n.configure(pen.camp(),"woodland",pen.centre().relative(pen.out(),-15),false);n.job("resident");n.setNoAi(true);n.setPos(at);w.addFreshEntity(n);return n;}
    @GameTest public void outsideFenceAndGateNeverRestartAnExitAndClearedActorsNeverReturnToAnExactPoint(GameTestHelper h){
        for(int rotation=0;rotation<4;rotation++){var out=Direction.from2DDataValue(rotation);var pen=pen(h.getLevel(),h.absolutePos(new BlockPos(8000+rotation*40,200,8000)),out);var n=npc(h.getLevel(),pen,Vec3.atBottomCenterOf(pen.centre()));var nav=(PenNavigation)n.getNavigation();var goal=nav.exitGoal();check(h,goal.canUse(),"A genuine interior occupant can leave");goal.start();n.setPos(Vec3.atBottomCenterOf(pen.gate().relative(out,6)));check(h,!goal.canContinueToUse(),"An actor already beyond the gate never turns back to its old exit coordinate");goal.stop();
            n.setPos(Vec3.atBottomCenterOf(pen.gate()).add(out.getStepX()*.25,0,out.getStepZ()*.25));check(h,!goal.canUse(),"Being immediately outside the gate is not being inside the pen");var right=out.getClockWise();n.setPos(Vec3.atBottomCenterOf(pen.centre()).add(right.getStepX()*4.3,0,right.getStepZ()*4.3));check(h,!goal.canUse(),"An outside neighbor along any fence side cannot trigger gate work");n.behavior="leave_pen";n.destination=pen.gate().relative(out,2);n.nextWork=Long.MAX_VALUE;CampLife.update(n,h.getLevel());check(h,!n.behavior.equals("leave_pen")&&!Objects.equals(n.destination,pen.gate().relative(out,2)),"The completed exit clears its stale work destination");n.discard();
        }h.succeed();
    }
}
