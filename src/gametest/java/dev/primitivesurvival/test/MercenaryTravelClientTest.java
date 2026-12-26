package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class MercenaryTravelClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}

    private static void travel(ServerPlayer owner, ServerLevel world) {
        for(int x=5;x<=11;x++)for(int z=5;z<=11;z++)
            world.setBlock(new BlockPos(x,219,z),Blocks.SHROOMLIGHT.defaultBlockState(),3);
        owner.teleportTo(world,8.5,220,8.5,Set.of(),0,0,true);
    }

    private static boolean together(ServerPlayer owner, List<UUID> ids) {
        return ids.stream().allMatch(id->owner.level().getEntity(id) instanceof TribeNpc npc && npc.distanceToSqr(owner)<90);
    }

    private static void verify(ServerPlayer owner,List<UUID> ids) {
        var positions=new HashSet<BlockPos>();
        check(MercenaryRoster.get(owner.level()).count(owner.getUUID())==3,"Three contracts");
        for(int i=0;i<ids.size();i++){
            var npc=(TribeNpc)owner.level().getEntity(ids.get(i));
            check(npc!=null&&npc.isAlive()&&owner.getUUID().equals(npc.employer())&&npc.commandMode()==i%2,"Contract and order");
            check(positions.add(npc.blockPosition())&&npc.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                &&npc.mercenaryInventory().getItem(11).getCount()==i+3,"Distinct landings, armor and cargo");
            for(var other:owner.level().getServer().getAllLevels())
                if(other!=owner.level())check(other.getEntity(ids.get(i))==null,"No duplicate");
        }
        PrimitiveSurvival.LOGGER.info("ESCORT_OK destination={} members=3",owner.level().dimension().identifier());
    }

    @Override public void runTest(ClientGameTestContext c) {
        var ids=new ArrayList<UUID>();
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Mercenary travel");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var owner=world.getConnection().getServerPlayer();
                owner.setGameMode(GameType.SURVIVAL);
                travel(owner,s.overworld());
                var roster=MercenaryRoster.get(owner.level());
                for(int i=0;i<3;i++){
                    var npc=Mercenary288Cases.npc(owner.level(),false,7.5+i,220,10.5);
                    CampLedger.get(owner.level()).register(npc);
                    npc.employ(owner.getUUID(),i%2);
                    npc.mercenaryInventory().setItem(11,new ItemStack(Items.BRICK,i+3));
                    npc.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
                    check(roster.claim(npc.getUUID(),owner.getUUID()),"Hire");
                    ids.add(npc.getUUID());
                }
                travel(owner,s.getLevel(Level.NETHER));
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.NETHER&&mc.gui.overlay()==null,900);
            world.getServer().waitFor(s->together(world.getConnection().getServerPlayer(),ids),240);
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
            world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(10.5,220,10.5));
            c.waitTicks(5);
            c.getInput().lookAt(135,9);
            c.waitTicks(16);
            c.takeScreenshot("mercenaries-nether");
            world.getServer().runOnServer(s->{
                var owner=world.getConnection().getServerPlayer();
                owner.setGameMode(GameType.SPECTATOR);
                travel(owner,s.getLevel(Level.END));
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.END&&mc.gui.overlay()==null,900);
            c.waitTicks(20);
            world.getServer().runOnServer(s->check(!together(world.getConnection().getServerPlayer(),ids),"No spectator recall"));
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var owner=world.getConnection().getServerPlayer();
                check(owner.level().dimension()==Level.END && owner.isSpectator(),"Reopen in End");
                for(var id:ids)check(s.getLevel(Level.NETHER).getEntity(id)==null,"Source is unloaded");
                owner.setGameMode(GameType.SURVIVAL);
            });
            world.getServer().waitFor(s->together(world.getConnection().getServerPlayer(),ids),400);
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
            world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(10.5,220,10.5));
            c.waitTicks(5);
            c.getInput().lookAt(135,9);
            c.waitTicks(16);
            c.takeScreenshot("mercenaries-end");
            world.getServer().runOnServer(s->{
                var owner=world.getConnection().getServerPlayer();
                var npc=(TribeNpc)owner.level().getEntity(ids.getFirst());
                MercenaryMenu.open(owner,npc);
            });
            MercenaryPortalClientTest.reject(c,"end");
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
            world.getServer().runOnServer(s->travel(world.getConnection().getServerPlayer(),s.overworld()));
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.OVERWORLD&&mc.gui.overlay()==null,900);
            world.getServer().waitFor(s->together(world.getConnection().getServerPlayer(),ids),240);
            world.getServer().runOnServer(s->{
                var owner=world.getConnection().getServerPlayer();
                verify(owner,ids);
                for(var id:ids)((TribeNpc)owner.level().getEntity(id)).setNoAi(false);
                owner.setGameMode(GameType.CREATIVE);
                // Exercise real portal contact and the small obsidian arrival platform.
                owner.setPortalCooldown(0);
                owner.level().setBlockAndUpdate(owner.blockPosition(),Blocks.END_PORTAL.defaultBlockState());
            });
            c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.END&&mc.gui.overlay()==null,900);
            world.getServer().waitFor(s->together(world.getConnection().getServerPlayer(),ids),240);
            c.waitTicks(25);
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
            c.waitFor(mc->mc.level.getEntitiesOfClass(TribeNpc.class,mc.player.getBoundingBox().inflate(10),
                npc->ids.contains(npc.getUUID())).size()==3,200);
            float[] facing=new float[1];
            c.runOnClient(mc->{
                var group=mc.level.getEntitiesOfClass(TribeNpc.class,mc.player.getBoundingBox().inflate(10),
                    npc->ids.contains(npc.getUUID()));
                double dx=0,dz=0;
                for(var npc:group){dx+=npc.getX()-mc.player.getX();dz+=npc.getZ()-mc.player.getZ();}
                facing[0]=(float)Math.toDegrees(Math.atan2(-dx,dz));
            });
            c.getInput().lookAt(facing[0],12);
            c.waitTicks(6);
            c.takeScreenshot("mercenaries-end-portal");
        }
    }
}
