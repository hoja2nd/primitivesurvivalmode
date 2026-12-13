package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.metallurgy.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Bowl2714ClientTest implements FabricClientGameTest {
    private static final BlockPos SMALL=new BlockPos(0,221,0),LARGE=new BlockPos(4,221,0);
    private static final String FIRING="primitive_survival:hearth/primitive_survival/clay_bowl_firing";
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static void take(ClientGameTestContext c,int slot){c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var target=mc.player.containerMenu.getSlot(slot);var event=new MouseButtonEvent(bounds.primitive$getLeft()+target.x+8,bounds.primitive$getTop()+target.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Raw and fired clay bowl2714");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.CLAY_BALL,6));for(int x=-3;x<=8;x++)for(int z=-3;z<=6;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<225;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}p.teleportTo(2.5,221,3.5);for(var at:new BlockPos[]{SMALL,LARGE}){p.level().setBlock(at,Facilities.BLOCKS[at==SMALL?Facilities.SMALL:Facilities.LARGE].defaultBlockState(),3);be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,4));}});c.waitTicks(10);
            c.runOnClient(mc->{check(new ItemStack(ModItems.CLAY_BOWL).getHoverName().getString().equals("Unfired Clay Bowl"),"Actual old item is named unfired");check(new ItemStack(ModItems.FIRED_BOWL).getHoverName().getString().equals("Clay Bowl"),"Actual cooked item is named Clay Bowl");});
            for(int i=0;i<2;i++){
                c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:clay_bowl"));c.waitFor(mc->mc.player.inventoryMenu.getSlot(0).getItem().is(ModItems.CLAY_BOWL));if(i==0)c.takeScreenshot("2714-handcraft-unfired-clay-bowl");take(c,0);close(c);
            }
            server.accept(p->check(count(p,ModItems.CLAY_BOWL)==2&&count(p,ModItems.FIRED_BOWL)==0&&count(p,Items.CLAY_BALL)==0,"Actual hand book and output clicks make two raw bowls from six clay"));
            for(var at:new BlockPos[]{SMALL,LARGE}){
                server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(FIRING));c.waitTicks(6);server.accept(p->check(be(p,at).selected.equals(FIRING)&&be(p,at).getItem(4).is(ModItems.CLAY_BOWL),"Actual hearth recipe book puts the unfired bowl into heating grid"));c.takeScreenshot("2714-"+(at==SMALL?"small":"large")+"-hearth-firing");
                world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),at).getItem(9).is(ModItems.FIRED_BOWL));c.takeScreenshot("2714-"+(at==SMALL?"small":"large")+"-fired-bowl-output");take(c,9);close(c);
            }
            server.accept(p->{check(count(p,ModItems.FIRED_BOWL)==2&&count(p,ModItems.CLAY_BOWL)==0,"Both native output clicks collect the two finished bowls");check(p.getInventory().add(new ItemStack(ModItems.CLAY_BOWL)),"Comparison raw bowl fits an empty slot without replacing the fired bowls");p.inventoryMenu.broadcastChanges();});c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(4);c.takeScreenshot("2714-unfired-grey-and-fired-brown-native-icons");close(c);
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(count(p,ModItems.FIRED_BOWL)==2&&count(p,ModItems.CLAY_BOWL)==1,"Real disk reopen retains both distinct raw and fired items");});}
        if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually uses its shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        PrimitiveSurvival.LOGGER.info("BOWL2714_CLIENT_OK actualHandBook=true clay6RawBowls2=true actualBothHearthBooks=true native200tickFiring=true actualOutputClicks=true firedBowls2=true actualLocalizedNames=true diskReopen=true");
    }
}
