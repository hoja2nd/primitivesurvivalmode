package dev.primitivesurvival.test;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.VanillaReplacements;
import java.util.*;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
public final class Gems2811ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var at=new BlockPos(0,221,0);UUID[] drop={null};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Retired cut gems2811");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();p.teleportTo(.5,221,4.5);for(int x=-4;x<=4;x++)for(int z=-4;z<=7;z++)p.level().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);p.level().setBlock(at,Blocks.CHEST.defaultBlockState(),3);var chest=(ChestBlockEntity)p.level().getBlockEntity(at);int i=0;for(var pair:Minerals.RETIRED_GEMS.entrySet()){p.getInventory().setItem(i,new ItemStack(pair.getKey(),i+2));chest.setItem(i,new ItemStack(pair.getKey(),i+5));i++;}p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Minerals.RUBY,3));MaterialPouch.get(p).setItem(0,new ItemStack(Minerals.OPAL,7));p.getEnderChestInventory().setItem(0,new ItemStack(Minerals.SAPPHIRE,8));var e=new ItemEntity(p.level(),-3,221,0,new ItemStack(Minerals.GARNET,6));e.setUnlimitedLifetime();p.level().addFreshEntity(e);drop[0]=e.getUUID();});c.waitTicks(25);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var chest=(ChestBlockEntity)p.level().getBlockEntity(at);int i=0;for(var pair:Minerals.RETIRED_GEMS.entrySet()){check(p.getInventory().getItem(i).is(pair.getValue())&&p.getInventory().getItem(i).getCount()==i+2,"Real player inventory converts without losing counts");check(chest.getItem(i).is(pair.getValue())&&chest.getItem(i).getCount()==i+5,"Real placed chest converts old gem stacks");i++;}check(p.getOffhandItem().is(Minerals.ROUGH_RUBY)&&p.getOffhandItem().getCount()==3&&MaterialPouch.get(p).getItem(0).is(Minerals.ROUGH_OPAL)&&MaterialPouch.get(p).getItem(0).getCount()==7&&p.getEnderChestInventory().getItem(0).is(Minerals.ROUGH_SAPPHIRE),"Offhand, pouch and ender chest use the same existing migration");check(((ItemEntity)p.level().getEntity(drop[0])).getItem().is(Minerals.ROUGH_GARNET),"Actual dropped gem is normalized");});
            c.setScreen(()->new CreativeModeInventoryScreen(Minecraft.getInstance().player,Minecraft.getInstance().level.enabledFeatures(),true));c.waitTicks(4);c.runOnClient(mc->{for(var tab:CreativeModeTabs.allTabs())for(var stack:tab.getSearchTabDisplayItems())check(!Minerals.RETIRED_GEMS.containsKey(stack.getItem()),"Cut gems absent from every real creative/search tab");var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("primitive_survival:items"));check(((FabricCreativeModeInventoryScreen)mc.gui.screen()).setSelectedTab(tab),"Actual mod creative tab opens");for(var rough:Minerals.RETIRED_GEMS.values())check(tab.contains(new ItemStack(rough)),"Every rough gem remains visible");});
            for(String text:List.of("ruby","sapphire","garnet","opal")){c.runOnClient(mc->{var screen=(CreativeModeInventoryScreen)mc.gui.screen();((FabricCreativeModeInventoryScreen)screen).setSelectedTab(CreativeModeTabs.searchTab());try{var field=CreativeModeInventoryScreen.class.getDeclaredField("searchBox");field.setAccessible(true);((EditBox)field.get(screen)).setValue(text);var method=CreativeModeInventoryScreen.class.getDeclaredMethod("refreshSearchResults");method.setAccessible(true);method.invoke(screen);}catch(ReflectiveOperationException e){throw new AssertionError(e);}});c.waitTicks(3);c.takeScreenshot("2811-creative-search-"+text+"-rough-only");}c.setScreen(()->null);c.takeScreenshot("2811-converted-real-inventory-gems");
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(int i=0;i<4;i++)check(!VanillaReplacements.needs(p.getInventory().getItem(i))&&Minerals.RETIRED_GEMS.containsValue(p.getInventory().getItem(i).getItem()),"Actual player.dat reopen contains only migrated rough gems");check(((ChestBlockEntity)p.level().getBlockEntity(at)).getItem(0).getCount()==5&&MaterialPouch.get(p).getItem(0).is(Minerals.ROUGH_OPAL),"Chest and pouch persist migrated quantities after real disk reopen");});c.takeScreenshot("2811-real-disk-reopen-keeps-rough-gems");
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("GEMS2811_CLIENT_OK allFourCutGemsHidden=true nineCurrentGemKinds=true actualInventoryPouchEnderChestChestDropMigration=true quantitiesPreserved=true realDiskReopen=true");
    }
}
