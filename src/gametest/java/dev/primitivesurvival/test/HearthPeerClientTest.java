package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.metallurgy.*;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import static dev.primitivesurvival.metallurgy.FacilityBlockEntity.*;

public final class HearthPeerClientTest implements FabricClientGameTest {
    private static final String GUEST="HearthGuest";
    private static final BlockPos POS=new BlockPos(2,301,2);
    private static final Path PORT=Path.of("C:/Projects/PrimitiveSurvival/.local/hearth-peer/port");
    private static final Path DONE=PORT.resolveSibling("done");

    @Override public void runTest(ClientGameTestContext c){
        try {
            if("guest".equals(System.getProperty("primitive.hearthPeer"))) guest(c);
            else host(c);
        } catch(IOException e){throw new AssertionError(e);}
    }

    private static void host(ClientGameTestContext c) throws IOException {
        Files.copy(Path.of("..","gameTest","eula.txt"),Path.of("eula.txt"),StandardCopyOption.REPLACE_EXISTING);
        Files.createDirectories(PORT.getParent());
        Files.deleteIfExists(DONE);
        var settings=new Properties();
        try(var socket=new ServerSocket(0)){settings.setProperty("server-port",Integer.toString(socket.getLocalPort()));}
        settings.setProperty("server-ip","127.0.0.1");
        settings.setProperty("online-mode","false");
        settings.setProperty("enforce-secure-profile","false");
        settings.setProperty("max-players","3");
        settings.setProperty("view-distance","4");
        settings.setProperty("simulation-distance","4");
        try(var server=c.worldBuilder().createServer(settings);var connection=server.connect()){
            connection.waitForChunksRender();
            server.runCommand("whitelist off");
            server.runOnServer(s->{
                var p=connection.getServerPlayer();
                var level=s.overworld();
                for(var pos:BlockPos.betweenClosed(0,300,0,6,300,6))level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);
                level.setBlock(POS,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(3.5,301,3.5);
                p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
                var be=(FacilityBlockEntity)level.getBlockEntity(POS);
                be.setItem(BELLOWS,new ItemStack(ModItems.BELLOWS));
                be.burn=be.totalBurn=4000;
                p.openMenu(be);
            });
            c.waitFor(mc->mc.player.containerMenu instanceof FacilityMenu);
            Files.writeString(PORT,settings.getProperty("server-port"));
            server.waitFor(s->s.getPlayerList().getPlayerByName(GUEST)!=null,2400);
            server.runOnServer(s->{
                var guest=s.getPlayerList().getPlayerByName(GUEST);
                guest.setGameMode(GameType.SURVIVAL);
                guest.teleportTo(1.5,301,3.5);
                guest.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
                var be=(FacilityBlockEntity)s.overworld().getBlockEntity(POS);
                guest.openMenu(be);
                be.setItem(4,new ItemStack(Items.IRON_INGOT));
                be.setItem(0,new ItemStack(ModItems.HEMATITE,2));
            });
            server.waitFor(s->((FacilityBlockEntity)s.overworld().getBlockEntity(POS)).cellProgress(4)>=20,100);
            c.runOnClient(mc->mc.player.closeContainer());
            server.waitFor(s->((FacilityBlockEntity)s.overworld().getBlockEntity(POS)).cellProgress(4)>=60,100);
            server.waitFor(s->s.getPlayerList().getPlayerByName(GUEST).containerMenu instanceof net.minecraft.world.inventory.InventoryMenu,200);
            int[] before=new int[2];
            server.runOnServer(s->{
                var be=(FacilityBlockEntity)s.overworld().getBlockEntity(POS);
                before[0]=be.cellProgress(0);
                before[1]=be.cellProgress(4);
            });
            c.waitTicks(20);
            server.runOnServer(s->{
                var be=(FacilityBlockEntity)s.overworld().getBlockEntity(POS);
                if(be.cellProgress(4)!=before[1]||be.cellProgress(0)<=before[0])throw new AssertionError("Last viewer left");
                connection.getServerPlayer().openMenu(be);
            });
            server.waitFor(s->((FacilityBlockEntity)s.overworld().getBlockEntity(POS)).getItem(OUTPUT).getCount()==2,160);
            server.runOnServer(s->{
                if(connection.getServerPlayer().getInventory().getItem(0).getDamageValue()!=1
                    ||s.getPlayerList().getPlayerByName(GUEST).getInventory().getItem(0).getDamageValue()!=0)
                    throw new AssertionError("Hammer ownership");
                System.out.println("HEARTH_PEER_OK pause="+before[1]+" viewers=2 output=2");
            });
            Files.writeString(DONE,"ok");
            server.waitFor(s->s.getPlayerList().getPlayerByName(GUEST)==null,300);
        } finally {
            Files.deleteIfExists(PORT);
            Files.deleteIfExists(DONE);
        }
    }

    private static void guest(ClientGameTestContext c) throws IOException {
        c.runOnClient(mc->{
            try {
                var field=mc.getClass().getDeclaredField("user");
                field.setAccessible(true);
                field.set(mc,new User(GUEST,UUID.randomUUID(),"FabricMC",Optional.empty(),Optional.empty()));
            } catch(ReflectiveOperationException e){throw new AssertionError(e);}
        });
        c.waitFor(mc->Files.exists(PORT),2400);
        String address="127.0.0.1:"+Files.readString(PORT).strip();
        c.runOnClient(mc->ConnectScreen.startConnecting(mc.gui.screen(),mc,ServerAddress.parseString(address),
            new ServerData("Shared hearth",address,ServerData.Type.OTHER),false,null));
        c.waitFor(mc->mc.player!=null&&mc.player.containerMenu instanceof FacilityMenu menu&&menu.cellGauge(4)>=5,900);
        c.takeScreenshot("330-second-viewer");
        c.runOnClient(mc->mc.player.closeContainer());
        c.waitFor(mc->Files.exists(DONE),400);
        c.runOnClient(mc->mc.disconnect(new TitleScreen(),false));
        c.waitFor(mc->mc.level==null);
    }
}
