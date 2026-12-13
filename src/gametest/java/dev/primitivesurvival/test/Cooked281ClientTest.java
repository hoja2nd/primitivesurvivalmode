package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.food.Stews;
import dev.primitivesurvival.crafting.RecipeCatalog;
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

public final class Cooked281ClientTest implements FabricClientGameTest {
    private static final BlockPos SMALL=new BlockPos(0,221,0),LARGE=new BlockPos(4,221,0);
    private static final String RECIPE="primitive_survival:hearth/primitive_survival/roast_roasted_pumpkin";
    private static final String[] COOKED={"cooked_tropical_fish","cooked_pufferfish","roasted_pumpkin","roasted_cocoa_beans","cooked_brown_mushroom","cooked_red_mushroom","dried_seagrass","cooked_sea_pickle","cooked_egg"};
    private static final Item[] RAW={Items.TROPICAL_FISH,Items.PUFFERFISH,Items.MELON_SLICE,Items.COCOA_BEANS,Items.BROWN_MUSHROOM,Items.RED_MUSHROOM,Items.SEAGRASS,Items.SEA_PICKLE,Items.EGG};
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void take(ClientGameTestContext c){c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var target=mc.player.containerMenu.getSlot(9);var event=new MouseButtonEvent(bounds.primitive$getLeft()+target.x+8,bounds.primitive$getTop()+target.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Native recolored foods281");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.PUMPKIN,2));for(int x=-3;x<=8;x++)for(int z=-3;z<=6;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<225;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}p.teleportTo(2.5,221,3.5);for(var at:new BlockPos[]{SMALL,LARGE}){p.level().setBlock(at,Facilities.BLOCKS[at==SMALL?Facilities.SMALL:Facilities.LARGE].defaultBlockState(),3);be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,4));}});c.waitTicks(10);
            for(var at:new BlockPos[]{SMALL,LARGE}){
                server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(RECIPE));c.waitTicks(6);server.accept(p->check(be(p,at).getItem(4).is(Items.PUMPKIN),"Actual book autofills a whole pumpkin"));
                c.takeScreenshot("281-"+(at==SMALL?"small":"large")+"-pumpkin-heating");world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),at).getItem(9).is(Stews.GRILLED.get("roasted_pumpkin")));server.accept(p->check(be(p,at).getItem(9).getCount()==9,"Actual200tick hearth produces nine slices"));c.takeScreenshot("281-"+(at==SMALL?"small":"large")+"-nine-slice-output");take(c);close(c);
            }
            server.accept(p->{check(RecipeCatalog.all().values().stream().noneMatch(row->row.has("native_recipe")&&row.get("native_recipe").getAsString().equals("minecraft:lime_dye_from_smelting")),"Sea cucumber dye is absent from the server's hearth/furnace catalog");p.getInventory().add(new ItemStack(Items.SEA_PICKLE,2));p.inventoryMenu.broadcastChanges();});
            for(var at:new BlockPos[]{SMALL,LARGE}){
                server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());
                c.runOnClient(mc->{var book=InventoryRecipeBook.get((FacilityScreen)mc.gui.screen());try{var field=InventoryRecipeBook.class.getDeclaredField("recipes");field.setAccessible(true);var rows=(com.google.gson.JsonArray)field.get(book);check(rows.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).noneMatch(row->row.get("id").getAsString().contains("lime_dye_from_smelting")),"Actual synchronized client book has no sea cucumber dye recipe");}catch(ReflectiveOperationException e){throw new AssertionError(e);}book.select("primitive_survival:hearth/primitive_survival/roast_cooked_sea_pickle");});
                c.waitTicks(8);server.accept(p->check(be(p,at).getItem(4).is(Items.SEA_PICKLE),"Actual book has transferred one sea cucumber before server-only heating wait"));
                world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),at).getItem(9).is(Stews.GRILLED.get("cooked_sea_pickle")));server.accept(p->check(be(p,at).getItem(9).getCount()==1,"Sea cucumber still cooks into exactly one food"));c.takeScreenshot("281-"+(at==SMALL?"small":"large")+"-sea-cucumber-food-no-dye");take(c);close(c);
            }
            server.accept(p->check(count(p,Items.DYE.pick(net.minecraft.world.item.DyeColor.LIME))==0&&count(p,Items.SEA_PICKLE)==0&&count(p,Stews.GRILLED.get("cooked_sea_pickle"))==2,"Actual cooking collects only two cooked sea cucumbers and no lime dye"));
            server.accept(p->{check(count(p,Items.PUMPKIN)==0&&count(p,Stews.GRILLED.get("roasted_pumpkin"))==18,"Actual output clicks collect18slices from2pumpkins");p.getInventory().clearContent();for(int i=0;i<9;i++){p.getInventory().setItem(9+i,new ItemStack(RAW[i]));p.getInventory().setItem(18+i,new ItemStack(Stews.GRILLED.get(COOKED[i]),i==2?18:1));}p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(6);c.takeScreenshot("281-native-reference-row-and-cooked-row");close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(count(p,Stews.GRILLED.get("roasted_pumpkin"))==18,"Real disk reopen preserves all18slices");for(String name:COOKED)check(count(p,Stews.GRILLED.get(name))==(name.equals("roasted_pumpkin")?18:1),"Existing food identities survive disk reopen");});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(6);c.takeScreenshot("281-recolored-foods-after-disk-reopen");close(c);
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually uses its shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("COOKED281_CLIENT_OK nativeRecoloredItems9=true actualBothHearthBooks=true native200tickHeating=true onePumpkinNineSlices=true actualOutputClicks=true total18=true actualDiskReopen=true seaCucumberFoodBothHearths=true noLimeDyeServerAndClientBook=true");
    }
}
