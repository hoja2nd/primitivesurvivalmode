package dev.primitivesurvival.tribes;

import dev.primitivesurvival.test.Mercenary288Cases;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MercenaryTravelGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    @GameTest public void onlyOwnerAndSafeLanding(GameTestHelper h) {
        var dest=h.getLevel();
        var source=dest.getServer().getLevel(Level.NETHER);
        var owner=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        var at=h.absolutePos(new BlockPos(2,175,2));
        owner.setPos(Vec3.atBottomCenterOf(at));
        owner.setYRot(0);
        var npc=Mercenary288Cases.npc(source,false,8.5,150,8.5);
        var id=npc.getUUID();
        var roster=MercenaryRoster.get(dest);
        var safe=at.offset(0,-1,1);
        var hot=at.offset(0,-1,-2);
        try {
            npc.employ(java.util.UUID.randomUUID(),1);
            dest.setBlock(safe,Blocks.STONE.defaultBlockState(),3);
            MercenaryRecall.recall(npc,owner,roster);
            check(!npc.isRemoved(),"Other employer");
            npc.employ(owner.getUUID(),1);
            roster.claim(id,owner.getUUID());
            roster.remember(npc,source);
            npc.mercenaryInventory().setItem(11,new ItemStack(Items.BRICK,7));
            dest.removeBlock(safe,false);
            dest.setBlock(hot,Blocks.MAGMA_BLOCK.defaultBlockState(),3);
            MercenaryRecall.recall(npc,owner,roster);
            check(!npc.isRemoved()&&roster.location(id).dimension().equals(Level.NETHER.identifier()),"Wait above magma");
            dest.setBlock(hot,Blocks.STONE.defaultBlockState(),3);
            dest.setBlock(hot.above(),Blocks.END_PORTAL.defaultBlockState(),3);
            dest.setBlock(safe,Blocks.STONE.defaultBlockState(),3);
            MercenaryRecall.recall(npc,owner,roster);
            check(npc.isRemoved()&&dest.getEntity(id) instanceof TribeNpc,"Transferred once");
            var arrived=(TribeNpc)dest.getEntity(id);
            check(arrived.blockPosition().equals(safe.above())&&!arrived.canUsePortal(false),"Visible ledge, no portal bounce");
            check(arrived.commandMode()==1&&arrived.mercenaryInventory().getItem(11).getCount()==7
                &&roster.location(id).dimension().equals(dest.dimension().identifier()),"Retain order, cargo and new location");
            Mercenaries.dismiss(arrived);
            check(arrived.canUsePortal(false)&&roster.count(owner.getUUID())==0,"Dismissal restores portal use");
        } finally {
            if(dest.getEntity(id) instanceof TribeNpc current)current.discard();
            if(!npc.isRemoved())npc.discard();
            roster.release(id);
            owner.discard();
            dest.removeBlock(safe,false);
            dest.removeBlock(hot.above(),false);
            dest.removeBlock(hot,false);
        }
        h.succeed();
    }
}
