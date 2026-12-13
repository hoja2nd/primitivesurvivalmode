package dev.primitivesurvival.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.food.*;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Two independent game processes, an offline dedicated server, and actual loopback TCP. */
public final class Stew280PeerClientTest implements FabricClientGameTest {
    private static final Path DIR=Path.of("C:/Projects/PrimitiveSurvival/.local/stew280-peer");
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void publish(String name,String value)throws Exception{
        Files.createDirectories(DIR);var temporary=DIR.resolve(name+".tmp");Files.writeString(temporary,value,StandardCharsets.UTF_8);Files.move(temporary,DIR.resolve(name),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
    }
    private static String read(String name)throws Exception{return Files.readString(DIR.resolve(name),StandardCharsets.UTF_8);}
    private static StewContents expected()throws Exception{return StewContents.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString(read("expected.json"))).getOrThrow();}
    private static void equip(ServerPlayer p,StewContents data){
        p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.removeAllEffects();p.getFoodData().setFoodLevel(0);p.getFoodData().setSaturation(0);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),3);
        p.teleportTo(.5,221,.5);p.getInventory().setItem(0,Stews.prepared(data));p.inventoryMenu.broadcastChanges();
    }
    @Override public void runTest(ClientGameTestContext c){
        try{if(System.getProperty("primitive.stew.peer", "host").equals("guest"))guest(c);else host(c);}
        catch(Exception e){throw new RuntimeException("Independent-client stew synchronization",e);}
    }
    private static void host(ClientGameTestContext c)throws Exception{
        var properties=new Properties();try(var port=new ServerSocket(0)){properties.setProperty("server-port",Integer.toString(port.getLocalPort()));}
        properties.setProperty("max-players","3");
        properties.setProperty("server-ip","127.0.0.1");properties.setProperty("online-mode","false");properties.setProperty("enforce-secure-profile","false");properties.setProperty("spawn-protection","0");properties.setProperty("view-distance","4");properties.setProperty("simulation-distance","4");
        try(var server=c.worldBuilder().createServer(properties);var connection=server.connect()){
            connection.waitForChunksRender();server.runCommand("whitelist off");publish("port.txt",properties.getProperty("server-port"));
            server.waitFor(s->s.getPlayerList().getPlayerByName("StewGuest280")!=null,4800);
            var data=server.computeOnServer(s->{var grid=new SimpleContainer(9);grid.setItem(4,new ItemStack(Stews.WATER_BOWL));int[] slots={0,1,2,3,5,6,7,8};Item[] foods={Items.BEEF,Items.COOKED_BEEF,BrewingItems.GINSENG,BrewingItems.CHILI,Items.BROWN_MUSHROOM,Items.HONEY_BOTTLE,Items.COOKED_SALMON,BrewingItems.EMMER};for(int i=0;i<8;i++)grid.setItem(slots[i],new ItemStack(foods[i]));return FoodRules.contents(grid).heated();});
            publish("expected.json",StewContents.CODEC.encodeStart(JsonOps.INSTANCE,data).getOrThrow().toString());
            server.runOnServer(s->{check(s.getPlayerList().getPlayerCount()==2,"Exactly two independent players connected");for(var p:s.getPlayerList().getPlayers())equip(p,data);});
            c.waitFor(mc->data.equals(mc.player.getMainHandItem().get(ModComponents.STEW)));
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("280-two-client-host-stew-data");c.runOnClient(mc->mc.player.closeContainer());publish("ready.txt","ready");
            // Fabric controls dedicated-server ticks separately from client ticks.
            var observed=new java.util.concurrent.atomic.AtomicInteger();server.waitFor(s->{if(observed.incrementAndGet()%40==0){var g=s.getPlayerList().getPlayerByName("StewGuest280");PrimitiveSurvival.LOGGER.info("STEW280_SERVER_EAT ticks={} guest={} using={} remaining={} item={}",observed.get(),g!=null,g!=null&&g.isUsingItem(),g==null?-1:g.getUseItemRemainingTicks(),g==null?"disconnected":g.getMainHandItem());}return Files.exists(DIR.resolve("consumed.txt"));},2400);
            server.runOnServer(s->{var guest=s.getPlayerList().getPlayerByName("StewGuest280");check(guest!=null&&guest.getMainHandItem().is(ModItems.FIRED_BOWL),"Guest C2S consumption returns exactly the fired bowl");check(guest.getFoodData().getFoodLevel()>=data.nutrition()-1,"Server applies stored hunger");for(var effect:data.herbs().effects())check(guest.hasEffect(BrewingEffects.effect(effect.id())),"Server applies weaker herb effects");check(data.equals(connection.getServerPlayer().getMainHandItem().get(ModComponents.STEW)),"Guest consumption does not change the host's identical soup");});
            publish("ack.txt","ok");server.waitFor(s->Files.exists(DIR.resolve("disconnected.txt")),1200);
            PrimitiveSurvival.LOGGER.info("STEW280_MULTIPLAYER_OK independentClients=2 transport=loopbackTCP server=dedicated ingredients=8 identicalComponents=true nativeC2SEating=true herbs=true emptyBowl=true hostUnchanged=true");
        }
    }
    private static void guest(ClientGameTestContext c)throws Exception{
        // The Fabric runner otherwise gives both separate processes the same offline Player0 identity.
        c.runOnClient(mc->{var field=mc.getClass().getDeclaredField("user");field.setAccessible(true);field.set(mc,new User("StewGuest280",UUID.nameUUIDFromBytes("OfflinePlayer:StewGuest280".getBytes(StandardCharsets.UTF_8)),"FabricMC",Optional.empty(),Optional.empty()));check(mc.getUser().getName().equals("StewGuest280"),"Independent guest identity");});
        c.waitFor(mc->Files.exists(DIR.resolve("port.txt")),4800);var address="127.0.0.1:"+read("port.txt").trim();
        c.runOnClient(mc->ConnectScreen.startConnecting(mc.gui.screen(),mc,ServerAddress.parseString(address),new ServerData("Stew280 dedicated QA",address,ServerData.Type.OTHER),false,null));
        c.waitFor(mc->mc.level!=null&&mc.player!=null&&mc.gui.screen()==null,2400);c.waitFor(mc->Files.exists(DIR.resolve("ready.txt")),2400);var data=expected();
        c.waitFor(mc->data.equals(mc.player.getMainHandItem().get(ModComponents.STEW))&&mc.player.getMainHandItem().has(DataComponents.FOOD)&&mc.player.getMainHandItem().has(DataComponents.CONSUMABLE));
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("280-two-client-guest-identical-stew");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);
        c.getInput().holdKey(o->o.keyUse);try{c.waitFor(mc->mc.player.getMainHandItem().is(ModItems.FIRED_BOWL),200);}catch(AssertionError e){c.takeScreenshot("280-guest-eat-failure");throw e;}finally{c.getInput().releaseKey(o->o.keyUse);}
        for(var effect:data.herbs().effects())c.waitFor(mc->mc.player.hasEffect(BrewingEffects.effect(effect.id())));
        c.takeScreenshot("280-two-client-guest-eaten-empty-bowl");publish("consumed.txt","ok");c.waitFor(mc->Files.exists(DIR.resolve("ack.txt")),1200);
        c.runOnClient(mc->mc.disconnect(new TitleScreen(),false));c.waitFor(mc->mc.level==null);publish("disconnected.txt","ok");
        PrimitiveSurvival.LOGGER.info("STEW280_GUEST_OK eightIngredientNetworkComponents=true actualMouseEating=true effectsSynced=true firedBowl=true");
    }
}
