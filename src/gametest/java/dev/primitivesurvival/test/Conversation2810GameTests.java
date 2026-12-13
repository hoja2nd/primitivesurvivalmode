package dev.primitivesurvival.test;
import dev.primitivesurvival.entities.AnimalBrainAccess;
import dev.primitivesurvival.tribes.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
public final class Conversation2810GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void nativeConversationStopsOnlyItsNpcFacesMovingViewerAndReleasesOnClose(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));var at=h.absolutePos(new BlockPos(2,110,2));for(int x=-5;x<=12;x++)for(int z=-5;z<=5;z++)h.getLevel().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);var n=Mercenary288Cases.npc(h.getLevel(),false,at.getX()+.5,at.getY(),at.getZ()+.5);n.setHomeTo(at.east(10),32);n.setNoAi(false);n.setYRot(90);p.setPos(n.position().add(3,0,0));TribeTrade.open(p,n);var start=n.position();var goal=((AnimalBrainAccess)(Object)n).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof TribeConversationGoal).findFirst().orElseThrow();
        for(int i=0;i<30;i++){n.setDeltaMovement(.3,n.getDeltaMovement().y,.2);n.tick();}check(h,p.containerMenu instanceof TradeMenu&&n.trading()&&goal.canUse()&&n.position().subtract(start).horizontalDistance()<.001,"Native conversation owns movement and clears stale walking/push while the actual menu remains open");check(h,Math.abs(Mth.wrapDegrees(n.getYRot()+90))<3,"NPC body turns toward viewer on its east side");p.setPos(start.add(0,0,3));for(int i=0;i<25;i++)n.tick();check(h,Math.abs(Mth.wrapDegrees(n.getYRot()))<3,"Open conversation follows viewer's changed position");p.closeContainer();check(h,!n.trading()&&!goal.canUse()&&n.conversationPlayer()==null,"Closing native trade clears only the conversation's movement/look ownership");n.returningFromCombat=true;for(int i=0;i<45;i++)n.tick();check(h,n.position().subtract(start).horizontalDistance()>1,"Existing camp walking resumes after menu closes");n.discard();h.succeed();
    }
}
