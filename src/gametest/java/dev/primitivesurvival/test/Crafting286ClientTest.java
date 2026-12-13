package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.Pines;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Crafting286ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static Object field(Object o,String name){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new AssertionError(e);}}
    private static Object invoke(Object o,String name,Class<?>[] types,Object... args){try{var m=o.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(o,args);}catch(Exception e){throw new AssertionError(e);}}
    private static InventoryRecipeBook book(){return InventoryRecipeBook.get((InventoryScreen)net.minecraft.client.Minecraft.getInstance().gui.screen());}
    private static JsonObject row(String id){return ((JsonArray)field(book(),"recipes")).asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.get("id").getAsString().equals(P+id)).findFirst().orElseThrow();}
    private static void inventory(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->book().hasCatalog());}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void reset(ServerPlayer p){Recipe282Cases.reset(p);CraftingGridReturns.forget(p);}
    private static void choose(ClientGameTestContext c,String id){c.runOnClient(mc->book().select(P+id));c.waitTicks(7);}
    private static Object ghost(String id,int cell,String item){
        if(item!=null){var choices=RecipeBookPresentation.ingredientChoices(row(id),cell);int index=choices.indexOf(item);check(index>=0,"Expected cycling ingredient "+item);try{var f=InventoryRecipeBook.class.getDeclaredField("ticks");f.setAccessible(true);f.set(book(),index*20+4);}catch(Exception e){throw new AssertionError(e);}}
        var ghosts=(List<?>)invoke(book(),"ghostCells",new Class<?>[]{JsonObject.class},row(id));return ghosts.stream().filter(g->(int)invoke(g,"cell",new Class<?>[]{})==cell).findFirst().orElseThrow();
    }
    private static void dot(ClientGameTestContext c,String id,int cell,String item,boolean expected,String screenshot){
        c.runOnClient(mc->{var g=ghost(id,cell,item);check((boolean)invoke(g,"craftable",new Class<?>[]{})==expected,"Actual ghost green dot matches available materials/tools/result: "+item);});c.takeScreenshot(screenshot);
    }
    private static void click(ClientGameTestContext c,net.minecraft.world.inventory.Slot slot){
        c.runOnClient(mc->{var origin=(ContainerScreenAccessor)mc.gui.screen();var e=new MouseButtonEvent(origin.primitive$getLeft()+slot.x+8,origin.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));mc.gui.screen().mouseClicked(e,false);mc.gui.screen().mouseReleased(e);});c.waitTicks(6);
    }
    private static void clickGhost(ClientGameTestContext c,String id,int cell,String item){
        c.runOnClient(mc->{var g=ghost(id,cell,item);var e=new MouseButtonEvent((int)invoke(g,"x",new Class<?>[]{})+8,(int)invoke(g,"y",new Class<?>[]{})+8,new MouseButtonInfo(1,0));check(mc.gui.screen().mouseClicked(e,false),"Ghost link handles actual mouse input");mc.gui.screen().mouseReleased(e);});c.waitTicks(7);
    }
    private static void clickInventory(ClientGameTestContext c,int index){var ref=new AtomicReference<net.minecraft.world.inventory.Slot>();c.runOnClient(mc->ref.set(mc.player.inventoryMenu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==index).findFirst().orElseThrow()));click(c,ref.get());}
    private static void clickGrid(ClientGameTestContext c,int cell){var ref=new AtomicReference<net.minecraft.world.inventory.Slot>();c.runOnClient(mc->ref.set(mc.player.inventoryMenu.getInputGridSlots().get(cell)));click(c,ref.get());}
    private static void take(ClientGameTestContext c){var ref=new AtomicReference<net.minecraft.world.inventory.Slot>();c.runOnClient(mc->ref.set(mc.player.inventoryMenu.getResultSlot()));click(c,ref.get());}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Crafting return and availability286");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);reset(p);for(var at:BlockPos.betweenClosed(new BlockPos(-3,220,-3),new BlockPos(3,220,3)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);p.inventoryMenu.broadcastChanges();});inventory(c);choose(c,"sand_separator");
            for(int cell:new int[]{6,7,8})dot(c,"sand_separator",cell,"minecraft:clay_ball",false,"286-pan-bottom-row-ghost-"+cell);
            server.accept(p->{p.getInventory().setItem(23,new ItemStack(Items.CLAY_BALL,6));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);choose(c,"sand_separator");server.accept(p->{for(int cell:new int[]{6,7,8})check(p.inventoryMenu.getCraftSlots().getItem(cell).getCount()==1,"Actual book places one clay per bottom cell");});c.takeScreenshot("286-pan-three-bottom-cells-loaded");choose(c,"rope");server.accept(p->check(p.getInventory().getItem(23).is(Items.CLAY_BALL)&&p.getInventory().getItem(23).getCount()==6&&p.inventoryMenu.getCraftSlots().isEmpty(),"Unavailable recipe returns loaded clay to exact inventory slot23"));c.takeScreenshot("286-unavailable-recipe-returns-original-slot");
            server.accept(p->{reset(p);p.getInventory().setItem(23,new ItemStack(Items.CLAY_BALL,3));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);clickInventory(c,23);clickGrid(c,0);server.accept(p->check(p.inventoryMenu.getCraftSlots().getItem(0).getCount()==3,"Actual C2S manual placement"));choose(c,"rope");server.accept(p->check(p.getInventory().getItem(23).getCount()==3&&p.inventoryMenu.getCraftSlots().isEmpty(),"Manual cursor placement returns to original source"));c.takeScreenshot("286-manual-material-returns-original-slot");
            server.accept(p->{reset(p);p.getInventory().setItem(24,new ItemStack(ModItems.CHERT_FLAKE));p.getInventory().setItem(8,new ItemStack(ModItems.STONE_KNIFE));MaterialPouch.get(p).setItem(42,new ItemStack(ModItems.BRANCH));p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(ModItems.ROPE));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);choose(c,"stone_axe");choose(c,"sand_separator");server.accept(p->check(p.getInventory().getItem(24).is(ModItems.CHERT_FLAKE)&&MaterialPouch.get(p).getItem(42).is(ModItems.BRANCH)&&p.getOffhandItem().is(ModItems.ROPE)&&p.inventoryMenu.getCraftSlots().isEmpty(),"Inventory/pouch/offhand all return to exact sources"));c.takeScreenshot("286-pouch-and-offhand-returned");
            server.accept(p->{reset(p);p.getInventory().setItem(23,new ItemStack(Items.CLAY_BALL,3));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);choose(c,"sand_separator");server.accept(p->{for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));for(int i=0;i<54;i++)MaterialPouch.get(p).setItem(i,new ItemStack(Items.COBBLESTONE,64));p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Items.COBBLESTONE,64));p.inventoryMenu.broadcastChanges();});choose(c,"rope");c.runOnClient(mc->check(book().selected().equals(P+"sand_separator")&&!book().hasGhostPreview()&&field(book(),"status").equals("return_space"),"Full storage rejects choice and clears optimistic ghost"));server.accept(p->{for(int cell:new int[]{6,7,8})check(p.inventoryMenu.getCraftSlots().getItem(cell).getCount()==1,"Failed return leaves all grid materials intact");});c.takeScreenshot("286-full-storage-keeps-materials-and-old-choice");
            server.accept(p->{reset(p);p.getInventory().setItem(23,new ItemStack(ModItems.CHERT_PEBBLE));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);choose(c,"stone_spear");dot(c,"stone_spear",1,P+"chert_flake",false,"286-material-dot-off-without-required-tool");server.accept(p->{p.getInventory().setItem(8,new ItemStack(ModItems.STONE_HAMMER));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);dot(c,"stone_spear",1,P+"chert_flake",true,"286-material-dot-on-with-required-tool");server.accept(p->{p.getInventory().setItem(8,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitTicks(25);dot(c,"stone_spear",1,P+"chert_flake",false,"286-material-dot-updates-after-tool-removed");
            server.accept(p->{reset(p);p.getInventory().setItem(23,new ItemStack(Pines.LOG));p.getInventory().setItem(7,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(8,new ItemStack(ModItems.IRON_HAMMER));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);choose(c,"bow_drill");dot(c,"bow_drill",6,"minecraft:oak_planks",false,"286-grouped-material-oak-unavailable");dot(c,"bow_drill",6,P+"pine_planks",true,"286-grouped-material-pine-available");
            server.accept(p->{reset(p);p.getInventory().setItem(23,new ItemStack(ModItems.PLANT_FIBER,2));p.getInventory().setItem(24,new ItemStack(Items.CLAY_BALL,3));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);choose(c,"stone_spear");dot(c,"stone_spear",2,P+"rope",false,"286-rope-dot-off-with-only-two-fibers");server.accept(p->{p.getInventory().getItem(23).grow(1);p.inventoryMenu.broadcastChanges();});c.waitTicks(25);dot(c,"stone_spear",2,P+"rope",true,"286-rope-dot-on-with-three-fibers");clickGhost(c,"stone_spear",2,P+"rope");c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.ROPE));c.takeScreenshot("286-green-dot-link-prepares-real-rope");take(c);server.accept(p->check(p.inventoryMenu.getCarried().is(ModItems.ROPE)&&p.inventoryMenu.getCarried().getCount()==1&&p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getNonEquipmentItems().stream().noneMatch(i->i.is(ModItems.PLANT_FIBER)),"Actual C2S green-dot recipe consumes three fibers once"));close(c);inventory(c);choose(c,"sand_separator");c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.UNFIRED_SAND_SEPARATOR));c.takeScreenshot("286-pan-final-native-three-clay-result");take(c);server.accept(p->check(p.inventoryMenu.getCarried().is(ModItems.UNFIRED_SAND_SEPARATOR)&&p.inventoryMenu.getCarried().getCount()==1&&p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getNonEquipmentItems().stream().noneMatch(i->i.is(Items.CLAY_BALL)),"Actual C2S pan consumes exactly three clay once"));close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var item:List.of(ModItems.ROPE,ModItems.UNFIRED_SAND_SEPARATOR))check(p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(item)).mapToInt(ItemStack::getCount).sum()==1,"Real disk reopen preserves both actual crafted results");});inventory(c);c.takeScreenshot("286-actual-crafted-results-after-disk-reopen");close(c);
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader enabled");}catch(Exception e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("CRAFTING286_CLIENT_OK panBottomThree=true actualBookAndManualReturn=true pouchOffhandOrigins=true fullAtomicRejection=true dotsRespectMaterialsToolsAndGroupedResults=true actualC2SCrafts2=true realDiskReopen=true");
    }
}
