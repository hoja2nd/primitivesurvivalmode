package dev.primitivesurvival.test;

import dev.primitivesurvival.tutorial.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.phys.*;

/** Actual finite trades with a full inventory: receipt into the pouch still advances the course. */
public final class Tutorial2830TradeEdgeClientTest implements FabricClientGameTest {
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void move(ClientGameTestContext c,int slot){c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(6);}
    private static void interact(ClientGameTestContext c,int id){c.runOnClient(mc->{var e=mc.level.getEntity(id);mc.gameMode.interact(mc.player,e,new EntityHitResult(e),InteractionHand.MAIN_HAND);});c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);}
    @Override public void runTest(ClientGameTestContext c){
        var path=c.computeOnClient(mc->mc.gameDirectory.toPath().resolve("saves/"+TutorialLessons.FOLDER));
        try(var w=new TestWorldSaveImpl(c,path).open()){
            w.getServer().runOnServer(s->w.getConnection().getServerPlayer().teleportTo(126,-60,.5));c.waitTicks(20);w.getConnection().waitForChunksRender();var resident=w.getServer().computeOnServer(s->s.overworld().getEntitiesOfClass(TribeNpc.class,new AABB(121,-62,-7,143,-53,7),n->n.entityTags().contains(TutorialFinale.RESIDENT)).getFirst());
            var trader=w.getServer().computeOnServer(s->s.overworld().getEntitiesOfClass(WanderingTrader.class,new AABB(121,-62,-7,143,-53,7)).getFirst());
            w.getServer().runOnServer(s->{var p=w.getConnection().getServerPlayer();p.teleportTo(126,-60,.5);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.getInventory().setItem(9,new ItemStack(Items.LEATHER,16));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);interact(c,resident.getId());move(c,0);move(c,TradeMenu.NPC_START);
            w.getServer().runOnServer(s->{var p=w.getConnection().getServerPlayer();for(int i=0;i<36;i++)if(p.getInventory().getItem(i).isEmpty())p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));p.containerMenu.broadcastChanges();});c.waitTicks(8);c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0));c.waitTicks(10);
            w.getServer().runOnServer(s->{var p=w.getConnection().getServerPlayer();check(p.getInventory().countItem(Minerals.GOLD_COIN)==0&&MaterialPouch.get(p).countItem(Minerals.GOLD_COIN)==1,"Gold is actually delivered into the pouch");check(TutorialNature.phase(s.overworld(),TutorialLessons.ALL.get(5))==2,"Pouch ownership advances the real resident-trade objective");p.closeContainer();p.teleportTo(135,-60,.5);});c.waitTicks(10);interact(c,trader.getId());move(c,TradeMenu.NPC_START);c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,2));c.waitTicks(8);move(c,36);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0));c.waitTicks(10);
            w.getServer().runOnServer(s->{var p=w.getConnection().getServerPlayer();check(MaterialPouch.get(p).countItem(Minerals.GOLD_COIN)==0&&MaterialPouch.get(p).items.stream().anyMatch(TutorialFinale::key),"A real pouch coin buys the finite key into the full inventory's pouch");check(TutorialNature.phase(s.overworld(),TutorialLessons.ALL.get(5))==3,"Key ownership in the pouch advances to opening the door");});c.takeScreenshot("2830-full-inventory-pouch-gold-and-key-trades");
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2830_TRADE_EDGE_OK fullInventory=true realCoinToPouch=true realPouchCoinPayment=true keyToPouch=true bothObjectivesAdvance=true");
    }
}
