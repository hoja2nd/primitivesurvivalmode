package dev.primitivesurvival.test;

import dev.primitivesurvival.dimensions.NetherFlask;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.PortalShape;

public final class MercenaryPortalClientTest implements FabricClientGameTest {
    private static final BlockPos HOME=new BlockPos(768,110,768), AWAY=new BlockPos(96,110,96);
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}

    private static void frame(ServerLevel w,BlockPos foot,boolean hot){
        for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++)for(int y=-1;y<=6;y++){
            var block=Math.abs(x)==9||Math.abs(z)==9||y==6 ? Blocks.GLASS
                :y==-1 ? (hot?Blocks.MAGMA_BLOCK:Blocks.SHROOMLIGHT)
                :z==-1&&Math.abs(x)<=2 ? Blocks.GLASS:Blocks.AIR;
            w.setBlock(foot.offset(x,y,z),block.defaultBlockState(),2);
        }
        for(int x=-1;x<=2;x++)for(int y=-1;y<=3;y++)
            if(x==-1||x==2||y==-1||y==3)w.setBlockAndUpdate(foot.offset(x,y,0),Blocks.OBSIDIAN.defaultBlockState());
    }

    static void reject(ClientGameTestContext c,String dimension){
        c.waitFor(mc->mc.player.containerMenu instanceof MercenaryMenu menu&&menu.state()==1,120);
        c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,3));
        c.waitFor(mc->mc.player.containerMenu instanceof MercenaryMenu menu&&menu.status()==6&&menu.count()==3,100);
        c.waitTicks(4);
        c.takeScreenshot("dismiss-refused-"+dimension);
        c.runOnClient(mc->mc.player.closeContainer());
        c.waitTicks(5);
    }

    private static void verify(ServerPlayer player,List<UUID> ids){
        var w=player.level();
        check(player.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Survival throughout");
        check(MercenaryRoster.get(w).count(player.getUUID())==3,"Full roster");
        Set<BlockPos> spots=new HashSet<>();
        for(int i=0;i<ids.size();i++){
            var id=ids.get(i);
            var n=(TribeNpc)w.getEntity(id);
            check(n!=null&&n.isAlive()&&n.employer().equals(player.getUUID())&&n.commandMode()==i%2,"Contract "+id);
            check(n.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)&&n.getMainHandItem().is(Items.IRON_AXE)
                &&n.getMainHandItem().getDamageValue()==11+i&&n.getHealth()==16+i,"Gear and HP "+id+" "+n.getHealth());
            check(n.mercenaryInventory().getItem(11).is(Items.BRICK)&&n.mercenaryInventory().getItem(11).getCount()==i+3,"Pack "+id);
            check(spots.add(n.blockPosition())&&!w.getBlockState(n.blockPosition().below()).is(Blocks.MAGMA_BLOCK),"Safe distinct spots");
            var camp=CampLedger.get(w).get(n.campId());
            check(!camp.destroyed()&&camp.dimension().equals(Level.OVERWORLD.identifier().toString()),"Camp remains in overworld");
            for(var other:w.getServer().getAllLevels())if(other!=w)check(other.getEntity(id)==null,"No duplicates");
        }
        System.out.println("PORTAL326 verified "+w.dimension().identifier()+" ids="+ids+" spots="+spots);
    }

    private static void enter(ClientGameTestContext c,boolean nether){
        c.getInput().lookAt(180,0);
        c.waitTicks(4);
        c.getInput().holdKey(o->o.keyUp);
        try {
            c.waitFor(mc->mc.player!=null&&mc.level!=null&&mc.level.getBlockState(mc.player.blockPosition()).is(Blocks.NETHER_PORTAL),100);
        } finally {c.getInput().releaseKey(o->o.keyUp);}
        c.takeScreenshot(nether?"enter-nether":"return-from-nether");
        c.waitFor(mc->mc.level!=null&&mc.level.dimension()==(nether?Level.NETHER:Level.OVERWORLD)&&mc.gui.overlay()==null,900);
    }

    @Override public void runTest(ClientGameTestContext c){
        List<UUID> ids=new ArrayList<>();
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->ui.setName("Survival portal escort")).create()){
            save=world.getWorldSave();
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                var w=s.overworld();
                var nether=s.getLevel(Level.NETHER);
                frame(w,HOME,false);
                frame(nether,AWAY,true);
                PortalShape.findEmptyPortalShape(nether,AWAY,Direction.Axis.X).orElseThrow().createPortalBlocks(nether);
                // Initial staging outside the frame. All subsequent movement uses client input.
                p.teleportTo(HOME.getX()+.5,HOME.getY(),HOME.getZ()+4.5);
                for(int i=0;i<5;i++)p.getInventory().setItem(i,new ItemStack(dev.primitivesurvival.metallurgy.Minerals.GOLD_COIN,64));
                for(int i=0;i<3;i++){
                    var n=Mercenary288Cases.npc(w,false,HOME.getX()+.5+(i==0?-2:i+1),HOME.getY(),HOME.getZ()+3.5);
                    check(Mercenaries.hire(p,n).equals("hired"),"Hire at camp "+i);
                    n.commandMode(i%2);
                    n.setHealth(16+i);
                    n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
                    var axe=new ItemStack(Items.IRON_AXE);axe.setDamageValue(11+i);
                    n.setItemSlot(EquipmentSlot.MAINHAND,axe);
                    n.mercenaryInventory().setItem(11,new ItemStack(Items.BRICK,3+i));
                    ids.add(n.getUUID());
                }
                var flask=new NetherFlask(w,p,new ItemStack(NetherFlask.LIT));
                flask.setPos(HOME.getX()+.5,HOME.getY()+1.7,HOME.getZ()+.5);
                flask.setDeltaMovement(0,-.6,0);
                w.addFreshEntity(flask);
            });
            world.getServer().waitFor(s->s.overworld().getBlockState(HOME).is(Blocks.NETHER_PORTAL),160);
            world.getConnection().waitForChunksRender();
            enter(c,true);
            c.waitTicks(25);
            world.getServer().runOnServer(s->{
                var w=s.getLevel(Level.NETHER);
                var p=world.getConnection().getServerPlayer();
                check(p.blockPosition().distSqr(AWAY)<5,"Linked portal "+p.position());
                for(var id:ids)check(w.getEntity(id)==null&&s.overworld().getEntity(id) instanceof TribeNpc,"Must wait while unsafe");
                for(int x:List.of(-2,-1,2))w.setBlockAndUpdate(AWAY.offset(x,-1,2),Blocks.SHROOMLIGHT.defaultBlockState());
            });
            world.getServer().waitFor(s->ids.stream().allMatch(id->s.getLevel(Level.NETHER).getEntity(id) instanceof TribeNpc),150);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                verify(p,ids);
                for(int x=0;x<=1;x++)for(int z=1;z<=6;z++)
                    p.level().setBlockAndUpdate(AWAY.offset(x,-1,z),Blocks.SHROOMLIGHT.defaultBlockState());
            });
            c.getInput().lookAt(0,0);c.waitTicks(4);
            c.getInput().holdKey(o->o.keyUp);
            try{c.waitFor(mc->mc.player.getZ()>AWAY.getZ()+2.4,80);}finally{c.getInput().releaseKey(o->o.keyUp);}
            c.waitTicks(8);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                MercenaryMenu.open(p,(TribeNpc)p.level().getEntity(ids.get(1)));
            });
            reject(c,"nether");
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
            var originalChunk=net.minecraft.world.level.ChunkPos.containing(HOME);
            world.getServer().waitFor(s->!s.overworld().areEntitiesLoaded(originalChunk.pack()),400);
            world.getServer().runOnServer(s->System.out.println("PORTAL326 source unloaded after reopen"));
            world.getServer().waitFor(s->!world.getConnection().getServerPlayer().isOnPortalCooldown(),400);
            enter(c,false);
            world.getServer().waitFor(s->ids.stream().allMatch(id->s.overworld().getEntity(id) instanceof TribeNpc),200);
            world.getServer().runOnServer(s->verify(world.getConnection().getServerPlayer(),ids));
            c.getInput().lookAt(0,0);c.waitTicks(4);
            c.getInput().holdKey(o->o.keyUp);
            try{c.waitFor(mc->mc.player.getZ()>HOME.getZ()+1.5,80);}finally{c.getInput().releaseKey(o->o.keyUp);}
            c.waitTicks(7);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                MercenaryMenu.open(p,(TribeNpc)p.level().getEntity(ids.get(1)));
            });
            c.waitFor(mc->mc.player.containerMenu instanceof MercenaryMenu menu&&menu.state()==1,100);
            c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,3));
            c.waitFor(mc->mc.gui.screen()==null,80);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                var n=(TribeNpc)p.level().getEntity(ids.get(1));
                check(!n.hired()&&n.returningFromCombat&&MercenaryRoster.get(p.level()).count(p.getUUID())==2,"Home dismissal");
                System.out.println("PORTAL326_OK");
            });
        }
    }
}
