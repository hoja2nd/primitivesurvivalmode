package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
public final class Molar2812ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static final List<Item> GEMS=List.of(Minerals.ROUGH_RUBY,Minerals.ROUGH_SAPPHIRE,Minerals.ROUGH_GARNET,Minerals.ROUGH_OPAL,Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD,Items.QUARTZ,Items.LAPIS_LAZULI);
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    private static void inventory(ClientGameTestContext c){c.getInput().pressKey(o->o.keyInventory);c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen);c.waitTicks(4);}
    private static CarcassEntity corpse(ServerPlayer p){var n=Mercenary288Cases.npc(p.level(),true,1.5,221,.5);return Mercenary288Cases.kill(n);}
    private static void clickSlot(ClientGameTestContext c,int index){c.runOnClient(mc->{var menu=mc.player.containerMenu;var slot=menu.getSlot(index);var origin=(ContainerScreenAccessor)mc.gui.screen();var event=new MouseButtonEvent(origin.primitive$getLeft()+slot.x+8,origin.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));mc.gui.screen().mouseClicked(event,false);mc.gui.screen().mouseReleased(event);});c.waitTicks(4);}
    private static void offer(ClientGameTestContext c){clickSlot(c,27);clickSlot(c,TradeMenu.GIVE_START);clickSlot(c,TradeMenu.NPC_START);clickSlot(c,TradeMenu.TAKE_START);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;UUID[] first={null},pending={null};var body=new AtomicReference<CarcassEntity>();var trader=new AtomicReference<TribeNpc>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Bound molar reputation and specimen art2812");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();java.util.function.Consumer<java.util.function.Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,221,2.5);p.getInventory().clearContent();for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int i=0;i<9;i++)p.getInventory().setItem(9+i,new ItemStack(GEMS.get(i)));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);inventory(c);c.runOnClient(mc->check(MolarReputation.count(mc.player)==0&&mc.player.inventoryMenu.slots.size()==51,"Initial bound counter is0 and adds no native inventory slots"));c.takeScreenshot("2812-inventory-zero-molars-left-of-shield-nine-reference-gems");close(c);
            server.accept(p->{body.set(corpse(p));first[0]=body.get().getUUID();body.get().interact(p,InteractionHand.MAIN_HAND,net.minecraft.world.phys.Vec3.ZERO);});c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);c.waitTicks(5);c.runOnClient(mc->check(((CorpseInventoryMenu)mc.player.containerMenu).hasTooth()&&!((CorpseInventoryMenu)mc.player.containerMenu).hasHammer(),"Actual corpse opens without a knife and shows exactly one virtual tooth requiring hammer"));c.takeScreenshot("2812-barbarian-corpse-virtual-molar-needs-hammer");c.clickScreenButton(Component.translatable("primitive.molar.name").getString());c.waitTicks(5);server.accept(p->check(MolarReputation.count(p)==0&&body.get().toothAvailable(),"Actual no-hammer button packet does not claim or grant anything"));
            server.accept(p->{p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->((CorpseInventoryMenu)mc.player.containerMenu).hasHammer());c.clickScreenButton(Component.translatable("primitive.molar.name").getString());c.waitFor(mc->MolarReputation.count(mc.player)==1&&!((CorpseInventoryMenu)mc.player.containerMenu).hasTooth());server.accept(p->check(MolarReputation.count(p)==1&&!body.get().toothAvailable()&&p.getInventory().getItem(0).getDamageValue()==1,"Actual C2S button awards one bound molar, wears Native hammer once and clears that corpse's action"));c.takeScreenshot("2812-one-extraction-clears-virtual-tooth-keeps-real-loot");close(c);inventory(c);c.takeScreenshot("2812-inventory-gray-x1-beside-shield");close(c);
            server.accept(p->{p.setAttached(MolarReputation.TYPE,127L);body.set(corpse(p));body.get().interact(p,InteractionHand.MAIN_HAND,net.minecraft.world.phys.Vec3.ZERO);});c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);c.waitTicks(4);c.clickScreenButton(Component.translatable("primitive.molar.name").getString());c.waitFor(mc->MolarReputation.count(mc.player)==128);close(c);server.accept(p->{body.set(corpse(p));pending[0]=body.get().getUUID();body.get().interact(p,InteractionHand.MAIN_HAND,net.minecraft.world.phys.Vec3.ZERO);});c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);c.waitTicks(4);c.clickScreenButton(Component.translatable("primitive.molar.name").getString());c.waitTicks(5);server.accept(p->check(MolarReputation.count(p)==129&&!body.get().toothAvailable()&&p.getInventory().getItem(0).getDamageValue()==3,"The actual corpse button and hammer work past the fair-price threshold"));c.takeScreenshot("2867-molar-count-129");close(c);inventory(c);c.takeScreenshot("2867-inventory-molar-count-129");close(c);
            server.accept(p->{p.setAttached(MolarReputation.TYPE,0L);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,12));var n=Mercenary288Cases.npc(p.level(),false,1.5,221,2.5);trader.set(n);n.stock().setItem(0,new ItemStack(Minerals.ROUGH_RUBY));TribeTrade.open(p,n);check(p.containerMenu instanceof TradeMenu,"Real friendly trader menu opens, allowed="+n.tradeAllowed(p));});c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);c.waitTicks(4);offer(c);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==2||((TradeMenu)mc.player.containerMenu).status()==8);c.takeScreenshot("2812-zero-reputation-12gold-cannot-buy-12base-gem");close(c);
            server.accept(p->{p.setAttached(MolarReputation.TYPE,128L);TribeTrade.open(p,trader.get());});c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);c.waitTicks(4);offer(c);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.takeScreenshot("2867-fair-price-reputation-exact-base-purchase-accepted");c.clickScreenButton(Component.translatable("primitive.trade.accept").getString());c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==6);server.accept(p->check(p.getInventory().getItem(0).is(Minerals.ROUGH_RUBY)&&p.getInventory().getItem(0).getCount()==1,"Actual mouse escrow and C2S exchange buy at exact base price"));close(c);
            server.accept(p->TribeTrade.open(p,trader.get()));c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);c.waitTicks(4);offer(c);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.clickScreenButton(Component.translatable("primitive.trade.accept").getString());c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==6);server.accept(p->check(p.getInventory().getItem(0).is(Minerals.GOLD_COIN)&&p.getInventory().getItem(0).getCount()==12,"The reverse real exchange sells at exact base too"));c.takeScreenshot("2867-fair-price-reputation-exact-base-sale-complete");close(c);
            server.accept(p->{
                p.getInventory().setItem(0,RecipeLessons.HORN_BOW.tablet());
                trader.get().stock().setItem(0,new ItemStack(Minerals.GOLD_COIN));
                TribeTrade.open(p,trader.get());
            });
            c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen
                &&screen.getMenu().getSlot(27).getItem().is(dev.primitivesurvival.records.ClayTablets.ITEM)
                &&screen.getMenu().getSlot(TradeMenu.NPC_START).getItem().is(Minerals.GOLD_COIN));
            offer(c);
            c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen&&screen.getMenu().status()==2
                &&RecipeLessons.onTablet(screen.getMenu().getSlot(TradeMenu.GIVE_START).getItem())==RecipeLessons.HORN_BOW
                &&screen.getMenu().getSlot(TradeMenu.TAKE_START).getItem().is(Minerals.GOLD_COIN));
            c.waitTicks(2);
            c.runOnClient(mc->{
                String label=Component.translatable("primitive.trade.accept").getString();
                check(mc.gui.screen().children().stream().anyMatch(child->child instanceof net.minecraft.client.gui.components.Button button
                    &&button.getMessage().getString().equals(label)&&!button.active),"The client disables acceptance for the zero-value tablet");
            });
            c.takeScreenshot("2878-recipe-tablet-has-zero-resale-credit");
            close(c);
            server.accept(p->check(RecipeLessons.onTablet(p.getInventory().getItem(0))==RecipeLessons.HORN_BOW
                &&trader.get().stock().getItem(0).is(Minerals.GOLD_COIN),"Closing a refused recipe tablet offer returns the tablet and coin"));
            server.accept(p->{
                p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN));
                trader.get().stock().clearContent();
                trader.get().stock().setItem(0,new ItemStack(ModItems.ROPE));
                trader.get().stock().setItem(1,new ItemStack(Minerals.GOLD_COIN,64));
                TribeTrade.open(p,trader.get());
            });
            c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen
                &&screen.getMenu().getSlot(TradeMenu.NPC_START).getItem().is(ModItems.ROPE)
                &&screen.getMenu().getSlot(TradeMenu.NPC_START+1).getItem().getCount()==64);
            offer(c);
            c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen&&screen.getMenu().status()==1);
            c.waitTicks(2);
            c.clickScreenButton(Component.translatable("primitive.trade.accept").getString());
            c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen&&screen.getMenu().status()==6);
            server.accept(p->check(trader.get().stock().countItem(Minerals.GOLD_COIN)==64
                &&p.getInventory().countItem(Minerals.GOLD_COIN)==0&&p.getInventory().countItem(ModItems.ROPE)==1,
                "An actual trade at full cash pays one coin, delivers the item and leaves the seller at 64"));
            c.takeScreenshot("2879-trade-completes-at-64-coin-cash-cap");
            close(c);
            server.accept(p->p.hurtServer(p.level(),p.damageSources().genericKill(),10000));c.waitFor(mc->mc.player!=null&&mc.player.isDeadOrDying());c.runOnClient(mc->mc.player.respawn());c.waitFor(mc->mc.player!=null&&!mc.player.isDeadOrDying());c.waitFor(mc->MolarReputation.count(mc.player)==128);server.accept(p->{check(MolarReputation.count(p)==128,"Actual death/Native respawn retains bound reputation without a drop");p.teleportTo(.5,221,2.5);p.getInventory().clearContent();for(int i=0;i<9;i++)p.getInventory().setItem(9+i,new ItemStack(GEMS.get(i)));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);inventory(c);c.takeScreenshot("2812-real-death-respawn-keeps-bound128-and-nine-gem-icons");close(c);
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<?>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone());inventory(c);c.takeScreenshot("2812-resource-reload-keeps-molar-ui-and-natural-specimen-art");close(c);
            if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shaders remain enabled");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(MolarReputation.count(p)==128,"Actual disk player.dat reopen preserves the bound count");var claimed=(CarcassEntity)p.level().getEntity(first[0]);var unclaimed=(CarcassEntity)p.level().getEntity(pending[0]);check(claimed!=null&&!claimed.toothAvailable()&&unclaimed!=null&&!unclaimed.toothAvailable(),"Real corpse NBT preserves claimed and unclaimed trophies independently");});c.waitFor(mc->MolarReputation.count(mc.player)==128);inventory(c);c.takeScreenshot("2812-real-disk-reopen-restores-bound-count-and-corpse-flags");close(c);
        }
        PrimitiveSurvival.LOGGER.info("MOLAR2812_CLIENT_OK actualHammerOnlyButton=true onePerCorpse=true ownerAttachmentSync=true countBeyond128=true nativeInventoryE=true actualBothWayBasePriceExchange=true actualDeathRespawn=true realDiskReopen=true gemArt9=true cappedNpcCashTrade=true");
    }
}
