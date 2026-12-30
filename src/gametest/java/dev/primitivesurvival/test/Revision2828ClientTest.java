package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.tutorial.TutorialWorldFiles;
import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.*;

public final class Revision2828ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void move(ClientGameTestContext c,int index){c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,index,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(5);}
    private static void useBlock(ClientGameTestContext c,BlockPos at){c.waitTicks(8);c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});
        c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        var directory=c.computeOnClient(mc->{check(mc.level==null,"Optional tutorial never auto-joins");return mc.gameDirectory.toPath().resolve("saves/"+TutorialWorldFiles.FOLDER);});
        check(Files.isRegularFile(directory.resolve("level.dat")),"Startup installed the complete saved world before selection");
        c.setScreen(()->new SelectWorldScreen(new TitleScreen()));c.waitTicks(35);c.takeScreenshot("2828-optional-tutorial-in-native-world-list");
        var save=new TestWorldSaveImpl(c,directory);var npc=new java.util.concurrent.atomic.AtomicReference<TribeNpc>();
        try(var world=save.open()){
            c.waitFor(mc->mc.gui.toastManager().getToast(net.minecraft.client.gui.components.toasts.TutorialToast.class,TutorialWorldGuide.class)!=null);c.waitTicks(50);c.takeScreenshot("2828-native-tutorial-toast-at-entrance");
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var w=s.overworld();var p=world.getConnection().getServerPlayer();check(w.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource,"Native save retains a flat generator");check(p.distanceToSqr(.5,-60,.5)<4,"New players start at the authored entrance");var sign=(SignBlockEntity)w.getBlockEntity(new BlockPos(0,-60,-9));check(sign!=null&&sign.isWaxed()&&sign.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString().equals("원시 생존 안내"),"Native signs retain authored Korean instructions");check(w.getBlockEntity(new BlockPos(64,-60,-3)) instanceof FacilityBlockEntity&&w.getBlockEntity(new BlockPos(35,-59,12)) instanceof dev.primitivesurvival.brewing.BrewingBlockEntity,"Metal and brewing facilities are already saved");check(((Container)w.getBlockEntity(new BlockPos(-3,-60,-3))).countItem(ModItems.PLANT_FIBER)==32,"The original training supplies are present");p.teleportTo(.5,-60,-5);});c.getInput().lookAt(180,16);c.waitTicks(12);c.takeScreenshot("2828-readable-native-korean-tutorial-sign");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(-2,-60,-1);});useBlock(c,new BlockPos(-3,-60,-3));c.waitFor(mc->mc.player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu);move(c,2);c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:rope"));world.getServer().waitFor(s->!world.getConnection().getServerPlayer().inventoryMenu.getCraftSlots().isEmpty());c.runOnClient(mc->{var request=RecipeBookPackets.message(mc.player.inventoryMenu);request.addProperty("craft",true);request.addProperty("count",1);request.addProperty("quick_move",true);InventoryRecipeBook.request(request);});world.getServer().waitFor(s->world.getConnection().getServerPlayer().getInventory().countItem(ModItems.ROPE)>0);c.takeScreenshot("2828-provided-chest-fiber-makes-real-rope");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(32.5,-60,-.5);});useBlock(c,new BlockPos(32,-60,-3));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);c.takeScreenshot("2828-preinstalled-small-hearth-opens");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(64.5,-60,15);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setItem(9,new ItemStack(Minerals.GOLD_COIN,8));p.getInventory().setItem(10,new ItemStack(Minerals.GOLD_COIN));p.getInventory().setItem(11,new ItemStack(Minerals.GOLD_COIN));var n=s.overworld().getEntitiesOfClass(TribeNpc.class,new AABB(60,-61,8,70,-55,18)).getFirst();npc.set(n);n.stock().clearContent();n.stock().setItem(0,new ItemStack(Minerals.GOLD_COIN,10));TribeTrade.open(p,n);});c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);move(c,0);move(c,TradeMenu.NPC_START);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==2);c.takeScreenshot("2828-trade-far-too-low");move(c,1);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==8);check(TribeTradeScreen.judgementColor(8)==0xffffff55,"Slight shortage uses native yellow text");c.takeScreenshot("2828-trade-slight-shortage-yellow");c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0));c.waitTicks(6);world.getServer().runOnServer(s->{var m=(TradeMenu)world.getConnection().getServerPlayer().containerMenu;check(m.give.countItem(Minerals.GOLD_COIN)==9&&m.take.countItem(Minerals.GOLD_COIN)==10,"A forged accept click cannot commit a near-short offer");});move(c,2);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.takeScreenshot("2828-trade-full-agreement");c.runOnClient(mc->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0));c.waitTicks(6);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getInventory().countItem(Minerals.GOLD_COIN)==10&&npc.get().stock().countItem(Minerals.GOLD_COIN)==10,"Full payment conserves currency");p.closeContainer();p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(31,-34,37);});c.getInput().lookAt(180,42);c.waitTicks(15);c.takeScreenshot("2828-complete-flat-tutorial-overview");
        }
        try{
            var before=Files.readAllBytes(directory.resolve("level.dat"));
            try(var archive=Revision2828ClientTest.class.getResourceAsStream("/tutorial/primitive-tutorial-v1.zip")){check(TutorialWorldFiles.install(directory.getParent().getParent(),archive).isEmpty(),"Reinstallation is skipped after play");}
            check(java.util.Arrays.equals(before,Files.readAllBytes(directory.resolve("level.dat"))),"Installer preserves native player changes byte for byte");
        }catch(java.io.IOException e){throw new RuntimeException(e);}
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{check(((Container)s.overworld().getBlockEntity(new BlockPos(-3,-60,-3))).countItem(ModItems.PLANT_FIBER)==0,"Used supplies stay used after native save/reopen");});c.takeScreenshot("2828-tutorial-progress-kept-after-native-reopen");}
        try(var ordinary=c.worldBuilder().adjustSettings(ui->ui.setName("Ordinary world has no tutorial overlay2828")).create()){
            ordinary.getConnection().waitForChunksRender();c.waitTicks(20);
            check(c.computeOnClient(mc->mc.gui.toastManager().getToast(net.minecraft.client.gui.components.toasts.TutorialToast.class,TutorialWorldGuide.class)==null),"Ordinary worlds have no map tutorial notifications");
        }
        PrimitiveSurvival.LOGGER.info("REVISION2828_CLIENT_OK startupInstall=true optionalWorldList=true flatNativeSave=true signs=true nativeTutorialToast=true ordinaryWorldNoGuide=true providedSuppliesCraft=true facilitiesOpen=true nearYellow=true underpaymentRejected=true diskReopen=true noWorldReset=true");
    }
}
