package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.metallurgy.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Native recipe-book packets, timed heat, actual output clicks and two full world reopens. */
public final class CoinageClientTest implements FabricClientGameTest {
    private static final BlockPos SMALL=new BlockPos(0,221,0),LARGE=new BlockPos(4,221,0);
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    private static void give(Consumer<Consumer<ServerPlayer>> server,Item item,int count){server.accept(p->{check(p.getInventory().add(new ItemStack(item,count)),"Fixture fits native inventory");p.inventoryMenu.broadcastChanges();});}
    private static void open(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,BlockPos at){
        server.accept(p->p.level().getBlockState(at).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));
        c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen s&&InventoryRecipeBook.get(s).hasCatalog());
    }
    private static void select(ClientGameTestContext c,String id){c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select("primitive_survival:"+id));c.waitTicks(6);}
    private static void take(ClientGameTestContext c,int index){
        c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(index);var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);
    }
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    private static void cook(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,BlockPos at,String recipe,Item expected,int duration){
        open(c,server,at);select(c,recipe);server.accept(p->check(be(p,at).selected.equals("primitive_survival:"+recipe)&&be(p,at).plan()!=null,"Actual book prepared "+recipe));
        c.waitTicks(duration+3);server.accept(p->check(be(p,at).getItem(9).is(expected),"Actual heat produced "+recipe));c.takeScreenshot("heat-"+recipe);take(c,9);server.accept(p->check(count(p,expected)>0&&p.containerMenu.getCarried().isEmpty(),"Native shift-click collected "+recipe));close(c);
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Coin casting 0.11.0");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{var w=p.level();for(int x=-3;x<=8;x++)for(int z=-2;z<=6;z++){w.setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),3);for(int y=221;y<=225;y++)w.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}p.setGameMode(GameType.SURVIVAL);p.teleportTo(2.5,221,3.5);p.getInventory().clearContent();
                w.setBlock(SMALL,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);w.setBlock(LARGE,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
                for(var at:new BlockPos[]{SMALL,LARGE}){be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,8));}
            });c.waitTicks(8);give(server,Items.CLAY_BALL,4);
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:unfired_coin_mold"));
            c.waitFor(mc->mc.player.inventoryMenu.getSlot(0).getItem().is(Minerals.UNFIRED_COIN_MOLD));server.accept(p->{for(int slot:new int[]{1,3,5,7})check(p.inventoryMenu.getCraftSlots().getItem(slot).is(Items.CLAY_BALL),"Actual hand book uses slots 2/4/6/8");});c.takeScreenshot("clay-cross-unfired-nine-cavity-mold");take(c,0);server.accept(p->check(count(p,Minerals.UNFIRED_COIN_MOLD)==1,"Hand output actually collected"));close(c);
            cook(c,server,SMALL,"coin_mold",Minerals.COIN_MOLD,200);
            give(server,Minerals.CASSITERITE,1);cook(c,server,SMALL,"smelt_cassiterite",Minerals.TIN_NUGGET,240);
            give(server,Minerals.GALENA,1);cook(c,server,SMALL,"smelt_galena",Minerals.LEAD_NUGGET,240);
            // Eight additional fixture nuggets isolate consolidation from nine repeated ore-heating waits.
            give(server,Minerals.TIN_NUGGET,8);give(server,Minerals.LEAD_NUGGET,8);
            cook(c,server,LARGE,"tin_ingot",Minerals.TIN_INGOT,240);cook(c,server,LARGE,"lead_ingot",Minerals.LEAD_INGOT,240);
            give(server,Items.COPPER_INGOT,2);give(server,Minerals.TIN_NUGGET,1);give(server,Minerals.ZINC_NUGGET,4);
            cook(c,server,LARGE,"bronze_ingot",Minerals.BRONZE_INGOT,240);cook(c,server,LARGE,"brass_ingot",Minerals.BRASS_INGOT,240);
            give(server,Items.GOLD_INGOT,2);open(c,server,LARGE);select(c,"gold_coin");select(c,"gold_coin");server.accept(p->check(be(p,LARGE).batch==2&&be(p,LARGE).getItem(5).getCount()==1,"Actual book queues two gold casts with one mold"));c.takeScreenshot("one-mold-two-gold-casts");c.waitTicks(485);
            server.accept(p->check(be(p,LARGE).getItem(9).is(Minerals.GOLD_COIN)&&be(p,LARGE).getItem(9).getCount()==18&&be(p,LARGE).getItem(5).getCount()==1,"Two timed gold casts produce eighteen coins and retain one mold"));c.takeScreenshot("eighteen-gold-coins-mold-retained");take(c,9);close(c);
            open(c,server,LARGE);select(c,"counterfeit_gold_coin");c.waitTicks(24);server.accept(p->check(be(p,LARGE).progress>0&&be(p,LARGE).progress<120&&be(p,LARGE).getItem(5).getCount()==1,"Brass casting is in progress before saving"));c.takeScreenshot("brass-coins-in-progress-before-reopen");close(c);
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->check(be(p,LARGE).selected.equals("primitive_survival:counterfeit_gold_coin")&&be(p,LARGE).progress>0&&be(p,LARGE).getItem(5).is(Minerals.COIN_MOLD),"Actual reopened hearth retains selected recipe, heat progress and mold"));c.waitTicks(245);open(c,server,LARGE);
            server.accept(p->check(be(p,LARGE).getItem(9).is(Minerals.COUNTERFEIT_GOLD_COIN)&&be(p,LARGE).getItem(9).getCount()==9&&be(p,LARGE).getItem(5).getCount()==1,"Saved brass cast completes once and keeps mold"));c.takeScreenshot("nine-counterfeit-coins-after-reopen");take(c,9);close(c);
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{check(count(p,Minerals.GOLD_COIN)==18&&count(p,Minerals.COUNTERFEIT_GOLD_COIN)==9&&count(p,Minerals.TIN_INGOT)==1&&count(p,Minerals.LEAD_INGOT)==1&&count(p,Minerals.BRONZE_INGOT)==1,"Finished coins and metals survive second actual reopen");check(be(p,LARGE).getItem(9).isEmpty()&&be(p,LARGE).getItem(5).getCount()==1,"No duplicate output and one original mold persists in hearth");});
            open(c,server,LARGE);take(c,5);close(c);give(server,ModItems.CLAY_POT,1);give(server,ModItems.CLAY_BOWL,1);give(server,ModItems.UNFIRED_SAND_SEPARATOR,1);give(server,Minerals.UNFIRED_COIN_MOLD,1);give(server,Minerals.TIN_NUGGET,1);give(server,Minerals.LEAD_NUGGET,1);
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(6);c.takeScreenshot("native-metal-coins-and-unfired-clay-icons");
            c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual shader active during new native UI/icons");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});close(c);
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_COINAGE_CLIENT_OK recipes=10 actualHandCross=true realBookPackets=true timedHeat=true tinLeadNuggets=true exactAlloys=true goldCoins=18 brassCoins=9 reusableMold=1 nativeOutputClicks=true actualReopens=2 shader=true");
    }
}
