package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.dimensions.PiglinMarket;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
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
    private static void purchaseLeather(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String type) {
        var seller = new AtomicReference<TradePartner>();
        int[] quantity = new int[1];
        server.accept(p -> {
            var level = p.level();
            var pos = p.position().add(0, 0, -2);
            TradePartner partner;
            if (type.equals("piglin")) {
                var pig = EntityTypes.PIGLIN.create(level, EntitySpawnReason.COMMAND);
                pig.setNoAi(true);
                pig.setPos(pos);
                level.addFreshEntity(pig);
                partner = (PiglinMarket.Partner)pig;
            } else if (type.equals("wandering")) {
                partner = (TradePartner)Trader2815GameTests.fixture(level, pos);
            } else {
                var npc = Tribes.TYPES.get(type).create(level, EntitySpawnReason.COMMAND);
                npc.configure(UUID.randomUUID(), type.equals("tribesman")?"woodland":"pale", BlockPos.containing(pos), false);
                npc.job("merchant");
                npc.setNoAi(true);
                npc.setPos(pos);
                level.addFreshEntity(npc);
                partner = npc;
            }
            seller.set(partner);
            p.getInventory().clearContent();
            if (partner instanceof PiglinMarket.Partner) p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            check(partner.tradeAllowed(p), type+" needs a valid customer before opening the trade");
            p.getInventory().setItem(9, new ItemStack(Minerals.GOLD_COIN));
            partner.stock().clearContent();
            double factor = partner instanceof TribeNpc ? 1 : 1.05 + Math.floorMod(partner.entity().getUUID().hashCode(),13)/100D;
            quantity[0] = (int)Math.floor(1 / (.05*factor) + 1e-9);
            partner.stock().setItem(0, new ItemStack(Items.LEATHER,quantity[0]));
            partner.stock().setItem(1, new ItemStack(Items.LEATHER));
            TribeTrade.open(p,partner);
        });
        c.waitFor(mc -> mc.player.containerMenu instanceof TradeMenu menu
            && menu.getSlot(TradeMenu.NPC_START).getItem().getCount() == quantity[0]);
        move(c,0);
        move(c,TradeMenu.NPC_START);
        c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==1);
        move(c,TradeMenu.NPC_START+1);
        c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==8);
        exchange(c);
        server.accept(p -> {
            var menu = (TradeMenu)p.containerMenu;
            check(menu.give.countItem(Minerals.GOLD_COIN)==1 && menu.take.countItem(Items.LEATHER)==quantity[0]+1,
                type+" must refuse one extra leather without spending the coin");
            p.closeContainer();
        });
        c.waitFor(mc -> mc.gui.screen()==null);
        server.accept(p -> {
            var partner = seller.get();
            check(p.getInventory().countItem(Minerals.GOLD_COIN)==1, "Closing returns the single coin");
            partner.stock().clearContent();
            partner.stock().setItem(0,new ItemStack(Items.LEATHER,quantity[0]));
            TribeTrade.open(p,partner);
        });
        c.waitFor(mc -> mc.player.containerMenu instanceof TradeMenu menu
            && menu.getSlot(TradeMenu.NPC_START).getItem().getCount()==quantity[0]);
        int coinSlot = c.computeOnClient(mc -> java.util.stream.IntStream.range(0,36)
            .filter(i -> mc.player.getInventory().getItem(i).is(Minerals.GOLD_COIN))
            .map(TradeMenu::inventorySlot).findFirst().orElseThrow());
        move(c,coinSlot);
        move(c,TradeMenu.NPC_START);
        c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==1);
        exchange(c);
        server.accept(p -> {
            var partner = seller.get();
            int coins = partner instanceof PiglinMarket.Partner pig ? pig.primitive$inventory().savings.countItem(Minerals.GOLD_COIN)
                : partner.stock().countItem(Minerals.GOLD_COIN);
            check(p.getInventory().countItem(Items.LEATHER)==quantity[0] && p.getInventory().countItem(Minerals.GOLD_COIN)==0
                && coins==1 && partner.stock().countItem(Items.LEATHER)==0, type+" must exchange one coin exactly once");
            System.out.println("TRADE_PURCHASING_POWER "+type+" leather="+quantity[0]+" gold=1");
            p.closeContainer();
            partner.entity().discard();
        });
        c.waitFor(mc -> mc.gui.screen()==null);
    }

    @Override public void runTest(ClientGameTestContext c){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave saved;var npc=new AtomicReference<TribeNpc>();var drink=new AtomicReference<ItemStack>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Actual fractional trade prices2825");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p -> {
                drink.set(Prices2825GameTests.infusion(BrewingItems.STIMULANT,"chili"));
                drink.get().set(DataComponents.CUSTOM_NAME,Component.literal("Named chili infusion"));
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();
                p.setAttached(MolarReputation.TYPE,128L);
                for (var at : BlockPos.betweenClosed(new BlockPos(-5,300,-5),new BlockPos(12,300,12)))
                    p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);
                p.teleportTo(3.5,301,5.5);
                p.resetFallDistance();
                p.setDeltaMovement(Vec3.ZERO);
                npc.set(Prices2825GameTests.merchant(p.level(),new Vec3(3.5,301,2.5)));
                npc.get().stock().setItem(0,new ItemStack(Minerals.GOLD_COIN));
                for (int slot=0;slot<8;slot++)
                    p.getInventory().setItem(9+slot,new ItemStack(ModItems.CHERT_PEBBLE,slot==7?51:64));
                p.getInventory().setItem(17,new ItemStack(ModItems.CHERT_PEBBLE));
                TribeTrade.open(p,npc.get());
            });
            c.waitFor(mc -> mc.player.containerMenu instanceof TradeMenu);
            for (int slot=0;slot<8;slot++) move(c,slot);
            move(c,TradeMenu.NPC_START);
            c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==8);
            exchange(c);
            server.accept(p -> {
                var menu=(TradeMenu)p.containerMenu;
                check(menu.give.countItem(ModItems.CHERT_PEBBLE)==499 && menu.take.countItem(Minerals.GOLD_COIN)==1,
                    "An underpaid native trade consumes neither side");
            });
            move(c,8);
            c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==1);
            exchange(c);
            server.accept(p -> {
                check(p.getInventory().countItem(Minerals.GOLD_COIN)==1 && npc.get().stock().countItem(ModItems.CHERT_PEBBLE)==500,
                    "500 pebbles for one coin");
                p.closeContainer();
                npc.get().discard();
            });
            c.waitFor(mc -> mc.gui.screen()==null);
            for (String type : List.of("tribesman","pale_tribesman","wandering","piglin"))
                purchaseLeather(c,server,type);
            server.accept(p -> {
                p.getInventory().clearContent();
                npc.set(Prices2825GameTests.merchant(p.level(),new Vec3(3.5,301,2.5)));
                npc.get().stock().setItem(0,drink.get().copy());
                p.getInventory().setItem(9,new ItemStack(BrewingItems.SPIRIT));
                p.getInventory().setItem(10,new ItemStack(ModItems.SMALL_BRANCH,5));
                TribeTrade.open(p,npc.get());
            });
            c.waitFor(mc -> mc.player.containerMenu instanceof TradeMenu);
            move(c,0);
            move(c,TradeMenu.NPC_START);
            c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==2);
            move(c,1);
            c.waitFor(mc -> ((TradeMenu)mc.player.containerMenu).status()==1);
            exchange(c);
            server.accept(p -> {
                check(p.getInventory().countItem(BrewingItems.STIMULANT)==1 && npc.get().stock().countItem(BrewingItems.SPIRIT)==1
                    && npc.get().stock().countItem(ModItems.SMALL_BRANCH)==5,"Actual infusion price applies to the finite transaction");
                p.closeContainer();
                npc.get().discard();
            });
            c.waitFor(mc -> mc.gui.screen()==null);
        }
        try(var world=saved.open()){world.getConnection().waitForChunksRender();c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var found=p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(BrewingItems.STIMULANT)).findFirst().orElseThrow();check(ItemStack.matches(found,drink.get())&&Math.abs(CampMarket.baseValue(found)-(23D/750+.01))<1e-9&&MolarReputation.count(p)==128,"Native player.dat reopen retains dose-aware pricing and reputation");});c.takeScreenshot("2825-native-disk-reopen-keeps-dose-aware-price");}
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRICES2825_CLIENT_OK actualTradeC2S=true rejectUnderpayment=true pebbles200ToGold1=true spirit3PlusHerb005=true finiteGoodsConserved=true doseAndNamePreserved=true diskReopen=true");
    }
}
