package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.Vec3;
public final class Gate2810GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest(maxTicks=100) public void farNpcCannotReopenAndFollowingNpcKeepsPassageOpen(GameTestHelper h){
        var w=h.getLevel();var pen=Gate2810Cases.pen(w,h.absolutePos(new BlockPos(2,130,2)));var n=Gate2810Cases.npc(w,pen,pen.centre().north(3));var nav=(PenNavigation)n.getNavigation();for(int i=0;i<30;i++)nav.open(pen);check(h,!Gate2810Cases.open(w,pen),"Distant occupant never opens the closed real fence gate");n.setPos(Vec3.atBottomCenterOf(pen.gate().north()));nav.open(pen);check(h,Gate2810Cases.open(w,pen),"Approaching resident can open a real gate");var following=Gate2810Cases.npc(w,pen,pen.gate().north(2));n.setPos(Vec3.atBottomCenterOf(pen.gate().south(8)));nav.tick();check(h,Gate2810Cases.open(w,pen),"Prior opener cannot close on a following resident within opening distance");following.setPos(Vec3.atBottomCenterOf(pen.centre().north(3)));
        h.runAfterDelay(21,()->{nav.tick();check(h,!Gate2810Cases.open(w,pen),"Once all residents clear the gate, it closes");for(int i=0;i<30;i++){nav.open(pen);((PenNavigation)following.getNavigation()).open(pen);}check(h,!Gate2810Cases.open(w,pen),"Former opener and distant inside resident cannot repeatedly reopen");w.setBlock(pen.gate(),w.getBlockState(pen.gate()).setValue(FenceGateBlock.OPEN,true),3);nav.open(pen);h.runAfterDelay(21,()->{nav.tick();check(h,Gate2810Cases.open(w,pen),"Unclaimed player-opened gate remains open");n.discard();following.discard();h.succeed();});});
    }
}
