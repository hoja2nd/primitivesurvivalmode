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

    @GameTest public void foreignDismissalIsAtomic(GameTestHelper h){
        var home=h.getLevel();
        var ledger=CampLedger.get(home);
        var roster=MercenaryRoster.get(home);
        for(var dimension:java.util.List.of(Level.NETHER,Level.END)){
            var foreign=home.getServer().getLevel(dimension);
            var at=new BlockPos(12,141,12);
            var npc=Mercenary288Cases.npc(home,false,12.5,141,12.5);
            var id=npc.getUUID();
            var owner=java.util.UUID.randomUUID();
            var second=java.util.UUID.randomUUID();
            var third=java.util.UUID.randomUUID();
            var camp=npc.campId();
            var foreignCamp=java.util.UUID.randomUUID();
            var old=foreign.getBlockState(at);
            try{
                ledger.register(npc);
                ledger.ensure(foreignCamp,foreign,at,npc.culture());
                var original=ledger.get(camp);
                var other=ledger.get(foreignCamp);
                check(roster.claim(id,owner)&&roster.claim(second,owner)&&roster.claim(third,owner),"Three contracts");
                npc.employ(owner,1);
                npc.mercenaryInventory().setItem(11,new ItemStack(Items.BRICK,7));
                npc.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
                npc=(TribeNpc)npc.teleport(new net.minecraft.world.level.portal.TeleportTransition(
                    foreign,Vec3.atBottomCenterOf(at.above()),Vec3.ZERO,0,0,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
                roster.remember(npc,foreign);
                foreign.setBlockAndUpdate(at,CampStandard.BLOCK.defaultBlockState());
                var marker=(CampStandard.Marker)foreign.getBlockEntity(at);
                marker.configure(foreignCamp,npc.culture());
                npc.hurtServer(foreign,npc.damageSources().generic(),1);
                for(TribeNpc current:java.util.List.of(npc,Mercenary288Cases.reload(npc))){
                    var before=Mercenary288Cases.save(current);
                    check(!Mercenaries.dismiss(current),"Reject dismissal in "+dimension);
                    check(before.equals(Mercenary288Cases.save(current))&&current.commandMode()==1&&owner.equals(current.employer())
                        &&current.mercenaryInventory().getItem(11).getCount()==7
                        &&current.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Unchanged NPC");
                    check(roster.count(owner)==3&&!roster.claim(java.util.UUID.randomUUID(),owner)
                        &&roster.location(id).dimension().equals(dimension.identifier()),"Roster and limit");
                }
                check(original.equals(ledger.get(camp))&&other.equals(ledger.get(foreignCamp)),"Unrelated camp at same coordinates");
                npc=(TribeNpc)npc.teleport(new net.minecraft.world.level.portal.TeleportTransition(
                    home,Vec3.atBottomCenterOf(at.above()),Vec3.ZERO,0,0,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
                check(Mercenaries.dismiss(npc)&&npc.returningFromCombat&&npc.destination.equals(at)
                    &&roster.count(owner)==2&&!npc.hired(),"Release only at home and resume return");
            }finally{
                foreign.setBlockAndUpdate(at,old);
                roster.release(id,owner);roster.release(second,owner);roster.release(third,owner);
                if(npc!=null)npc.discard();
            }
        }
        h.succeed();
    }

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
            CampLedger.get(dest).ensure(npc.campId(),dest,at,npc.culture());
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
            check(Mercenaries.dismiss(arrived)&&arrived.returningFromCombat,"Home dismissal begins return");
            check(arrived.canUsePortal(false)&&roster.count(owner.getUUID())==0,"Dismissal restores portal use");
        } finally {
            if(dest.getEntity(id) instanceof TribeNpc current)current.discard();
            if(!npc.isRemoved())npc.discard();
            roster.release(id,owner.getUUID());
            owner.discard();
            dest.removeBlock(safe,false);
            dest.removeBlock(hot.above(),false);
            dest.removeBlock(hot,false);
        }
        h.succeed();
    }
}
