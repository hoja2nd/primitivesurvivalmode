package dev.primitivesurvival.test;
import dev.primitivesurvival.entities.AnimalBrainAccess;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

/** Two real native goal selectors and pathfinders share a fenced gate, then stay outside. */
public final class Pen2824ClientCases {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    public static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        var npcs=new ArrayList<TribeNpc>();var pen=new PenNavigation.Pen[1];int[] changes={0};boolean[] previous={false};
        server.accept(p->{pen[0]=Pen2824GameTests.pen(p.level(),new BlockPos(30,301,0),Direction.SOUTH);for(int x=-4;x<=4;x++)for(int z=-5;z<=5;z++)if((Math.abs(x)==4||Math.abs(z)==5)&&!(x==0&&z==5))p.level().setBlock(pen[0].centre().offset(x,0,z),Blocks.OAK_FENCE.defaultBlockState(),3);p.teleportTo(36.5,301,9.5);p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);for(int i=0;i<2;i++){var n=Pen2824GameTests.npc(p.level(),pen[0],Vec3.atBottomCenterOf(pen[0].centre()).add(i*.8-.4,0,2));var goals=((AnimalBrainAccess)(Object)n).primitive$goals();goals.removeAllGoals(g->true);goals.addGoal(1,((PenNavigation)n.getNavigation()).exitGoal());n.setNoAi(false);npcs.add(n);}});
        c.getInput().lookAt(135,15);
        for(int i=0;i<32;i++){final int t=i;c.waitTicks(10);server.accept(p->{boolean open=p.level().getBlockState(pen[0].gate()).getValue(FenceGateBlock.OPEN);if(open!=previous[0]){changes[0]++;previous[0]=open;}if(t%4==0)dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PEN2824_TRACE t={} gate={} actors={}",t,open,npcs.stream().map(n->n.position()+" path="+n.getNavigation().getPath()).toList());});if(i==5||i==15)c.takeScreenshot("2824-two-residents-gate-passage-"+i);}
        server.accept(p->{for(var n:npcs)check(n.isAlive()&&!((PenNavigation)n.getNavigation()).exitGoal().canUse()&&n.getZ()>pen[0].gate().getZ()+2.5,"Both real NPCs clear the gate without returning to one exact waypoint: "+n.position());check(!previous[0]&&changes[0]>=2&&changes[0]<=2,"The shared gate opens and closes once for both residents: "+changes[0]);});
        int last=changes[0];for(int i=0;i<12;i++){c.waitTicks(10);server.accept(p->{boolean open=p.level().getBlockState(pen[0].gate()).getValue(FenceGateBlock.OPEN);if(open!=previous[0]){changes[0]++;previous[0]=open;}});}server.accept(p->{check(changes[0]==last,"Neither NPC reopens a closed gate or repeats its exit route");npcs.forEach(TribeNpc::discard);});c.takeScreenshot("2824-both-residents-cleared-gate-stays-closed");
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PEN2824_CLIENT_OK realNPCs=2 nativeNavigation=true openCloseTransitions={} noRepeatAfterClear=true",changes[0]);
    }
}
