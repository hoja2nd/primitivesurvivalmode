package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.tribes.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Actual native trade requests, fractional comparisons, conserved goods and saved potion metadata. */
public final class Prices2825ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void move(ClientGameTestContext c,int slot){c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(3);}
    private static void exchange(ClientGameTestContext c){c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0));c.waitTicks(6);}
    @Override public void runTest(ClientGameTestContext c){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave saved;var npc=new AtomicReference<TribeNpc>();var drink=new AtomicReference<ItemStack>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Actual fractional trade prices2825");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{drink.set(Prices2825GameTests.infusion(BrewingItems.STIMULANT,"chili"));drink.get().set(DataComponents.CUSTOM_NAME,Component.literal("Named chili infusion"));p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();p.setAttached(MolarReputation.TYPE,128L);for(var at:BlockPos.betweenClosed(new BlockPos(-5,300,-5),new BlockPos(12,300,12)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(3.5,301,5.5);p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);npc.set(Prices2825GameTests.merchant(p.level(),new Vec3(3.5,301,2.5)));npc.get().stock().setItem(0,new ItemStack(Minerals.GOLD_COIN));p.getInventory().setItem(9,new ItemStack(ModItems.CHERT_PEBBLE,20));TribeTrade.open(p,npc.get());});c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);move(c,0);move(c,TradeMenu.NPC_START);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==2);c.takeScreenshot("2825-twenty-pebbles-worth-only-0point1-gold");exchange(c);server.accept(p->{var m=(TradeMenu)p.containerMenu;check(m.give.countItem(ModItems.CHERT_PEBBLE)==20&&m.take.countItem(Minerals.GOLD_COIN)==1,"An underpaid native trade consumes neither side");p.getInventory().setItem(9,new ItemStack(ModItems.CHERT_PEBBLE,64));p.getInventory().setItem(10,new ItemStack(ModItems.CHERT_PEBBLE,64));p.getInventory().setItem(11,new ItemStack(ModItems.CHERT_PEBBLE,52));p.containerMenu.broadcastChanges();});c.waitTicks(4);for(int slot=0;slot<3;slot++)move(c,slot);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.takeScreenshot("2825-exact-200-pebbles-for-one-gold");exchange(c);server.accept(p->{check(p.getInventory().countItem(Minerals.GOLD_COIN)==1&&npc.get().stock().countItem(ModItems.CHERT_PEBBLE)==200,"Real C2S exchange conserves all200 pebbles and exactly one coin");p.closeContainer();});c.waitFor(mc->mc.gui.screen()==null);
            server.accept(p->{p.getInventory().clearContent();npc.get().stock().clearContent();npc.get().stock().setItem(0,drink.get().copy());p.getInventory().setItem(9,new ItemStack(Minerals.GOLD_COIN,3));p.getInventory().setItem(10,new ItemStack(ModItems.SMALL_BRANCH,10));TribeTrade.open(p,npc.get());});c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);move(c,0);move(c,TradeMenu.NPC_START);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==8);c.takeScreenshot("2825-spirit-price-does-not-cover-contained-herb");move(c,1);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.takeScreenshot("2825-three-gold-plus-ten-branches-equals-3point05");exchange(c);server.accept(p->{check(p.getInventory().countItem(BrewingItems.STIMULANT)==1&&npc.get().stock().countItem(Minerals.GOLD_COIN)==3&&npc.get().stock().countItem(ModItems.SMALL_BRANCH)==10,"Actual infusion price applies to the finite transaction");var received=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(BrewingItems.STIMULANT)).findFirst().orElseThrow();check(ItemStack.matches(received,drink.get())&&Math.abs(CampMarket.baseValue(received)-3.05)<1e-9,"Price calculation preserves the named dose, effects and quantity");p.closeContainer();npc.get().discard();});c.waitFor(mc->mc.gui.screen()==null);c.takeScreenshot("2825-bought-infusion-preserves-herbs-and-name");
        }
        try(var world=saved.open()){world.getConnection().waitForChunksRender();c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var found=p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(BrewingItems.STIMULANT)).findFirst().orElseThrow();check(ItemStack.matches(found,drink.get())&&Math.abs(CampMarket.baseValue(found)-3.05)<1e-9&&MolarReputation.count(p)==128,"Native player.dat reopen retains dose-aware pricing and reputation");});c.takeScreenshot("2825-native-disk-reopen-keeps-dose-aware-price");}
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRICES2825_CLIENT_OK actualTradeC2S=true rejectUnderpayment=true pebbles200ToGold1=true spirit3PlusHerb005=true finiteGoodsConserved=true doseAndNamePreserved=true diskReopen=true");
    }
}
