package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.metallurgy.Minerals;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Two JVM clients and a real dedicated server over loopback TCP. No user runtime or world. */
public final class Revision2828PeerClientTest implements FabricClientGameTest {
    private static final Path DIR=Path.of("C:/Projects/PrimitiveSurvival/.local/qa2828-peer");
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void signal(String name,String value)throws Exception{Files.createDirectories(DIR);var p=DIR.resolve(name+".tmp");Files.writeString(p,value,StandardCharsets.UTF_8);Files.move(p,DIR.resolve(name),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
    private static String read(String name)throws Exception{return Files.readString(DIR.resolve(name),StandardCharsets.UTF_8).trim();}
    private static void move(ClientGameTestContext c,int index){c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,index,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(4);}
    private static void accept(ClientGameTestContext c){c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0));c.waitTicks(6);}
    private static void interact(ClientGameTestContext c,int entity){c.runOnClient(mc->{var target=mc.level.getEntity(entity);check(target!=null,"Remote entity is synchronized");mc.gameMode.interact(mc.player,target,new net.minecraft.world.phys.EntityHitResult(target),InteractionHand.MAIN_HAND);});}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);}
    private static void connect(ClientGameTestContext c,String address){c.runOnClient(mc->ConnectScreen.startConnecting(mc.gui.screen(),mc,ServerAddress.parseString(address),new ServerData("Primitive2828 dedicated QA",address,ServerData.Type.OTHER),false,null));c.waitFor(mc->mc.player!=null&&mc.level!=null&&mc.gui.screen()==null,2400);}
    @Override public void runTest(ClientGameTestContext c){try{if(System.getProperty("primitive.qa2828.peer","host").equals("guest"))guest(c);else host(c);}catch(Exception e){throw new RuntimeException(e);}}
    private static int gold(net.minecraft.server.level.ServerPlayer p){return p.getInventory().countItem(Minerals.GOLD_COIN);}
    private static void host(ClientGameTestContext c)throws Exception{
        var props=new Properties();try(var port=new ServerSocket(0)){props.setProperty("server-port",Integer.toString(port.getLocalPort()));}
        props.setProperty("server-ip","127.0.0.1");props.setProperty("online-mode","false");props.setProperty("enforce-secure-profile","false");props.setProperty("spawn-protection","0");props.setProperty("view-distance","4");props.setProperty("simulation-distance","4");props.setProperty("max-players","3");
        try(var server=c.worldBuilder().createServer(props);var connection=server.connect()){
            connection.waitForChunksRender();server.runCommand("whitelist off");signal("port",props.getProperty("server-port"));server.waitFor(s->s.getPlayerList().getPlayerByName("PeerGuest2828")!=null,4800);
            var npc=new java.util.concurrent.atomic.AtomicReference<TribeNpc>();var corpse=new java.util.concurrent.atomic.AtomicReference<CarcassEntity>();
            server.runOnServer(s->{var w=s.overworld();for(int x=-6;x<=9;x++)for(int z=-6;z<=9;z++)w.setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),3);int index=0;for(var p:s.getPlayerList().getPlayers()){p.setGameMode(GameType.SURVIVAL);p.setAttached(MolarReputation.TYPE,128L);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();p.getInventory().setItem(0,new ItemStack(ModItems.STONE_KNIFE));p.getInventory().setItem(9,new ItemStack(Minerals.GOLD_COIN,9));p.getInventory().setItem(10,new ItemStack(Minerals.GOLD_COIN));p.teleportTo(3.5+index++,221,5.5);p.resetFallDistance();p.inventoryMenu.broadcastChanges();}var n=Prices2825GameTests.merchant(w,new net.minecraft.world.phys.Vec3(3.5,221,3.5));var reserve=new ItemStack(Minerals.GOLD_COIN,10);reserve.set(DataComponents.CUSTOM_NAME,Component.literal("Peer reserve"));n.stock().setItem(0,reserve);n.stock().setItem(1,new ItemStack(ModItems.RESIN,5));npc.set(n);});
            signal("merchant",Integer.toString(npc.get().getId()));c.waitTicks(15);interact(c,npc.get().getId());c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);move(c,0);move(c,TradeMenu.NPC_START);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==8);c.takeScreenshot("2828-peer-host-yellow-slight-shortage");signal("host-trading","ready");
            server.waitFor(s->Files.exists(DIR.resolve("guest-lock-attempt")),2400);server.runOnServer(s->{check(connection.getServerPlayer().containerMenu instanceof TradeMenu m&&m.holds(npc.get()),"Second client cannot take the active trader lock");});
            move(c,1);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);accept(c);close(c);
            server.runOnServer(s->{check(gold(connection.getServerPlayer())==10&&connection.getServerPlayer().getInventory().getNonEquipmentItems().stream().anyMatch(i->i.getCount()==10&&i.has(DataComponents.CUSTOM_NAME)),"Host receives exactly the named finite reserve");});signal("host-trade-done","ok");
            server.waitFor(s->Files.exists(DIR.resolve("guest-trade-done")),2400);
            server.runOnServer(s->{var g=s.getPlayerList().getPlayerByName("PeerGuest2828");check(g.getInventory().countItem(ModItems.RESIN)==5&&gold(g)==9&&npc.get().stock().countItem(ModItems.RESIN)==0,"Guest C2S trade conserves actual resin and gold");check(gold(g)+gold(connection.getServerPlayer())+npc.get().stock().countItem(Minerals.GOLD_COIN)==30,"Both trades conserve all thirty coins");var animal=EntityTypes.CHICKEN.create(s.overworld(),EntitySpawnReason.COMMAND);animal.setPos(4,221,3.5);var body=Carcasses.create(s.overworld(),animal);for(int i=0;i<body.getContainerSize();i++)body.setItem(i,ItemStack.EMPTY);body.setItem(0,new ItemStack(Items.CHICKEN));corpse.set(body);});
            signal("corpse",Integer.toString(corpse.get().getId()));c.waitTicks(10);interact(c,corpse.get().getId());c.waitFor(mc->mc.player.containerMenu instanceof CarcassMenu);server.waitFor(s->Files.exists(DIR.resolve("guest-carcass-ready")),2400);signal("loot-go","go");move(c,0);close(c);signal("host-loot-done","done");server.waitFor(s->Files.exists(DIR.resolve("guest-loot-done")),2400);
            server.runOnServer(s->{check(s.getPlayerList().getPlayers().stream().mapToInt(p->p.getInventory().countItem(Items.CHICKEN)).sum()==1&&corpse.get().getItem(0).isEmpty(),"Two real client requests collect the shared single portion exactly once");});signal("loot-checked","ok");
            server.waitFor(s->s.getPlayerList().getPlayerByName("PeerGuest2828")==null,2400);signal("disconnect-seen","ok");server.waitFor(s->s.getPlayerList().getPlayerByName("PeerGuest2828")!=null,4800);
            server.runOnServer(s->{var g=s.getPlayerList().getPlayerByName("PeerGuest2828");check(gold(g)==9&&g.getInventory().countItem(ModItems.RESIN)==5,"Native disconnect/save/rejoin retains guest inventory");check(gold(g)+gold(connection.getServerPlayer())+npc.get().stock().countItem(Minerals.GOLD_COIN)==30,"Reconnect cannot duplicate currency");});signal("rejoin-checked","ok");server.waitFor(s->Files.exists(DIR.resolve("guest-finished")),2400);
            PrimitiveSurvival.LOGGER.info("REVISION2828_MULTIPLAYER_OK independentClients=2 transport=loopbackTCP dedicated=true actualTradePackets=true traderLock=true nearShortageYellow=true finiteCurrency30=true sharedCarcassPortion1=true nativeSaveReconnect=true WAN=unmeasured");
        }
    }
    private static void guest(ClientGameTestContext c)throws Exception{
        c.runOnClient(mc->{var field=mc.getClass().getDeclaredField("user");field.setAccessible(true);field.set(mc,new User("PeerGuest2828",UUID.nameUUIDFromBytes("OfflinePlayer:PeerGuest2828".getBytes(StandardCharsets.UTF_8)),"FabricMC",Optional.empty(),Optional.empty()));});
        c.waitFor(mc->Files.exists(DIR.resolve("port")),4800);var address="127.0.0.1:"+read("port");connect(c,address);c.waitFor(mc->Files.exists(DIR.resolve("host-trading")),2400);int merchant=Integer.parseInt(read("merchant"));interact(c,merchant);c.waitTicks(15);signal("guest-lock-attempt","done");c.waitFor(mc->Files.exists(DIR.resolve("host-trade-done")),2400);close(c);interact(c,merchant);c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);move(c,1);move(c,TradeMenu.NPC_START+1);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.takeScreenshot("2828-peer-guest-agreement");accept(c);close(c);signal("guest-trade-done","done");
        c.waitFor(mc->Files.exists(DIR.resolve("corpse")),2400);c.waitTicks(10);interact(c,Integer.parseInt(read("corpse")));c.waitFor(mc->mc.player.containerMenu instanceof CarcassMenu);signal("guest-carcass-ready","ready");c.waitFor(mc->Files.exists(DIR.resolve("loot-go")),2400);move(c,0);close(c);signal("guest-loot-done","done");c.waitFor(mc->Files.exists(DIR.resolve("loot-checked")),2400);
        c.runOnClient(mc->mc.disconnect(new TitleScreen(),false));c.waitFor(mc->mc.level==null);c.waitFor(mc->Files.exists(DIR.resolve("disconnect-seen")),2400);connect(c,address);c.waitFor(mc->Files.exists(DIR.resolve("rejoin-checked")),2400);c.takeScreenshot("2828-peer-guest-native-rejoin");c.runOnClient(mc->mc.disconnect(new TitleScreen(),false));c.waitFor(mc->mc.level==null);signal("guest-finished","done");PrimitiveSurvival.LOGGER.info("REVISION2828_GUEST_OK actualTradeAndCarcassPackets=true rejoinedSameIdentity=true");
    }
}
