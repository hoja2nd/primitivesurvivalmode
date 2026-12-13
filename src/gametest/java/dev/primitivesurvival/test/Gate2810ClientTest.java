package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
public final class Gate2810ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Near-only camp fence gate2810");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();var npc=new AtomicReference<TribeNpc>();var pen=new AtomicReference<PenNavigation.Pen>();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.teleportTo(6.5,221,8.5);var row=Gate2810Cases.pen(p.level(),new BlockPos(0,221,0));pen.set(row);npc.set(Gate2810Cases.npc(p.level(),row,row.centre().north(3)));for(int i=0;i<50;i++)((PenNavigation)npc.get().getNavigation()).open(row);check(!Gate2810Cases.open(p.level(),row),"Distant occupant cannot operate real fence gate");});c.waitTicks(8);c.getInput().lookAt(pen.get().gate());c.waitTicks(25);c.takeScreenshot("2810-distant-tribesman-leaves-gate-closed");
            world.getServer().runOnServer(s->{var n=npc.get();n.setOnGround(true);var nav=(PenNavigation)n.getNavigation();var exit=nav.exitGoal();check(exit.canUse(),"Registered pen occupant uses existing Native exit goal");exit.start();exit.tick();check(!Gate2810Cases.open((net.minecraft.server.level.ServerLevel)n.level(),pen.get())&&nav.getPath()!=null&&nav.getPath().canReach(),"Distant occupant can path to the inside of a closed gate without opening remotely; grounded="+n.onGround()+" pos="+n.position()+" path="+nav.getPath()+" target="+nav.getTargetPos());exit.stop();n.setNoAi(false);});c.waitTicks(95);
            world.getServer().runOnServer(s->{var n=npc.get();var row=pen.get();check(n.getZ()>row.gate().getZ()+1.3,"Native AI actually walks to the closed gate, opens nearby and exits the one-block pen: "+n.position());check(!row.contains(n.getX(),n.getY(),n.getZ(),n.getBbWidth()/2),"Resident reaches outside pen");n.setNoAi(true);n.getNavigation().stop();n.setPos(Vec3.atBottomCenterOf(row.gate().south(8)));});c.waitTicks(25);world.getServer().runOnServer(s->{var n=npc.get();((PenNavigation)n.getNavigation()).tick();check(!Gate2810Cases.open((net.minecraft.server.level.ServerLevel)n.level(),pen.get()),"Clear gate closes after actual exit");});c.takeScreenshot("2810-native-pen-exit-then-gate-closes");
            world.getServer().runOnServer(s->{var n=npc.get();for(int i=0;i<50;i++)((PenNavigation)n.getNavigation()).open(pen.get());check(!Gate2810Cases.open((net.minecraft.server.level.ServerLevel)n.level(),pen.get()),"Former opener at distance does not reopen gate");});c.waitTicks(25);c.takeScreenshot("2810-no-distant-gate-reopen-loop");
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("GATE2810_CLIENT_OK remoteOpenBlocked=true closedGateApproachPath=true realNativePenExit=true closesOnceClear=true noDistantReopenLoop=true");
    }
}
