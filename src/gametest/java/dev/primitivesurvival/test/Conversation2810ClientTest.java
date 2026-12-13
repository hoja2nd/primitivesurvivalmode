package dev.primitivesurvival.test;
import dev.primitivesurvival.client.TribeTradeScreen;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Conversation2810ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));TestWorldSave save;UUID[] id={null};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Tribal conversation pause and facing2810");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();var npc=new AtomicReference<TribeNpc>();var buddy=new AtomicReference<TribeNpc>();var start=new AtomicReference<Vec3>();var otherStart=new AtomicReference<Vec3>();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-5;x<=18;x++)for(int z=-5;z<=12;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,6.5);p.getInventory().clearContent();var n=Mercenary288Cases.npc(p.level(),false,.5,221,3.5);n.setHomeTo(new BlockPos(10,221,3),32);n.setNoAi(false);npc.set(n);id[0]=n.getUUID();start.set(n.position());var b=Mercenary288Cases.npc(p.level(),false,4.5,221,3.5);b.setHomeTo(new BlockPos(13,221,3),32);b.setNoAi(false);buddy.set(b);otherStart.set(b.position());TribeTrade.open(p,n);});c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);c.waitTicks(35);
            world.getServer().runOnServer(s->{var n=npc.get();check(n.position().subtract(start.get()).horizontalDistance()<.01&&n.trading()&&Math.abs(Mth.wrapDegrees(n.getYRot()))<3,"Actual open trade stops only its NPC and turns body toward player");check(buddy.get().position().subtract(otherStart.get()).horizontalDistance()>1,"Other NPC continues existing walking while one is in conversation");});c.takeScreenshot("2810-open-trade-npc-stops-and-faces-viewer");
            world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(3.5,221,3.5));c.waitTicks(25);world.getServer().runOnServer(s->check(npc.get().trading()&&npc.get().position().subtract(start.get()).horizontalDistance()<.01&&Math.abs(Mth.wrapDegrees(npc.get().getYRot()+90))<3,"Same open menu follows viewer after moving to another side"));c.takeScreenshot("2810-open-trade-turns-toward-moved-viewer");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(40);world.getServer().runOnServer(s->check(!npc.get().trading()&&npc.get().conversationPlayer()==null&&npc.get().position().subtract(start.get()).horizontalDistance()>1,"Actual close packet releases pause and native movement resumes"));c.takeScreenshot("2810-close-trade-releases-only-that-npc");
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=(TribeNpc)p.level().getEntity(id[0]);check(n!=null&&!n.trading()&&n.conversationPlayer()==null,"Reopen never retains a stale player/menu pause reference");});c.takeScreenshot("2810-disk-reopen-has-no-stale-conversation-pause");
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("CONVERSATION2810_CLIENT_OK actualOpenStopsOnlyNpc=true bodyFacesViewer=true followsMovedViewer=true actualCloseResumesWalking=true realDiskReopenClearsPause=true");
    }
}
