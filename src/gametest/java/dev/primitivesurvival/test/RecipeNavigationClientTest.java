package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Actual menu clicks, received catalogs and server selection; no lower-panel preview. */
public final class RecipeNavigationClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Object field(Object o,String name){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new AssertionError(e);}}
    private static void set(Object o,String name,Object value){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);}catch(Exception e){throw new AssertionError(e);}}
    private static Object invoke(Object o,String name,Class<?>[] types,Object... args){try{var m=o.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(o,args);}catch(Exception e){throw new AssertionError(e);}}
    private static InventoryRecipeBook book(){return InventoryRecipeBook.get((InventoryScreen)net.minecraft.client.Minecraft.getInstance().gui.screen());}
    private static JsonObject row(String id){return ((JsonArray)field(book(),"recipes")).asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.get("id").getAsString().equals(P+id)).findFirst().orElseThrow();}
    private static void inventory(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->book().hasCatalog());}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void choose(ClientGameTestContext c,String id){c.runOnClient(mc->book().select(P+id));c.waitTicks(6);}
    private static void click(ClientGameTestContext c,int cell,String item){
        c.runOnClient(mc->{
            var source=(JsonObject)((Optional<?>)invoke(book(),"displayed",new Class<?>[]{})).orElseThrow();
            if(item!=null){var choices=RecipeBookPresentation.ingredientChoices(source,cell);int index=choices.indexOf(P+item);check(index>=0,"Requested cycling material exists");set(book(),"ticks",index*20);}
            var ghosts=(List<?>)invoke(book(),"ghostCells",new Class<?>[]{JsonObject.class},source);
            var ghost=ghosts.stream().filter(g->(int)invoke(g,"cell",new Class<?>[]{})==cell).findFirst().orElseThrow();
            var origin=(ContainerScreenAccessor)mc.gui.screen();var slot=mc.player.inventoryMenu.getInputGridSlots().get(cell);
            int x=(int)invoke(ghost,"x",new Class<?>[]{}),y=(int)invoke(ghost,"y",new Class<?>[]{});
            check(x==origin.primitive$getLeft()+slot.x&&y==origin.primitive$getTop()+slot.y,"Ghosts occupy ordinary grid, never lower book panel");
            var event=new MouseButtonEvent(x+8,y+8,new MouseButtonInfo(1,0));check(mc.gui.screen().mouseClicked(event,false),"Actual ghost click handled");mc.gui.screen().mouseReleased(event);
        });c.waitTicks(6);
    }
    private static void selected(ClientGameTestContext c,String id){
        c.runOnClient(mc->{check(book().selected().equals(P+id),"Received selected recipe is "+id+": "+book().selected());
            var rows=(List<?>)invoke(book(),"filtered",new Class<?>[]{});int index=-1;for(int i=0;i<rows.size();i++)if(((JsonObject)rows.get(i)).get("id").getAsString().equals(P+id))index=i;
            check(index>=0&&(int)field(book(),"page")==index/((int)field(book(),"columns")*3),"Target card is on visible filtered page");
        });
    }
    private static void hover(ClientGameTestContext c,int cell){double[] cursor=new double[2];c.runOnClient(mc->{var origin=(ContainerScreenAccessor)mc.gui.screen();var slot=mc.player.inventoryMenu.getInputGridSlots().get(cell);cursor[0]=(origin.primitive$getLeft()+slot.x+8)*(double)mc.getWindow().getScreenWidth()/mc.gui.screen().width;cursor[1]=(origin.primitive$getTop()+slot.y+8)*(double)mc.getWindow().getScreenHeight()/mc.gui.screen().height;});c.getInput().setCursorPos(cursor[0],cursor[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Hand ingredient navigation285");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();var server=world.getServer();
            server.runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);Recipe282Cases.reset(p);for(var at:BlockPos.betweenClosed(new BlockPos(-3,220,-3),new BlockPos(3,220,3)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);p.inventoryMenu.broadcastChanges();});inventory(c);
            c.runOnClient(mc->{var tabs=mc.gui.screen().children().stream().filter(w->w instanceof Button b&&b.getWidth()==20&&b.getHeight()==22).map(w->((Button)w).getMessage().getString()).toList();check(tabs.equals(List.of("전체","도구","전투","건축","기술","기타")),"Hand bookmarks unchanged");});
            choose(c,"wooden_javelin");c.clickScreenButton("전투");c.runOnClient(mc->((EditBox)field(book(),"search")).setValue("투창"));c.takeScreenshot("285-source-javelin-search-and-combat");
            click(c,2,"stone_spear");selected(c,"stone_spear");hover(c,2);c.takeScreenshot("285-first-hop-spear-in-normal-grid");
            click(c,2,"rope");selected(c,"rope");hover(c,4);c.takeScreenshot("285-second-hop-rope-in-normal-grid");c.waitTicks(25);selected(c,"rope");
            click(c,4,null);selected(c,"hay_fiber");c.runOnClient(mc->check(((Deque<?>)field(book(),"history")).size()==3,"Third valid hand recipe adds history"));c.takeScreenshot("285-third-hop-fiber-in-normal-grid");
            c.clickScreenButton("↶");c.waitTicks(6);selected(c,"rope");c.clickScreenButton("↶");c.waitTicks(6);selected(c,"stone_spear");click(c,4,null);selected(c,"stone_spear");c.runOnClient(mc->check(((Deque<?>)field(book(),"history")).size()==1,"Gathered branch adds no history"));c.takeScreenshot("285-gathered-branch-does-not-navigate");
            c.clickScreenButton("↶");c.waitTicks(6);selected(c,"wooden_javelin");c.runOnClient(mc->{check(((EditBox)field(book(),"search")).getValue().equals("투창")&&field(book(),"category").equals("combat"),"Back restores original search/category");check(((Deque<?>)field(book(),"history")).isEmpty(),"Recursive history consumed");});c.takeScreenshot("285-back-restores-original-filtered-recipe");
            for(String id:List.of("forged_iron_pickaxe","bronze_spear","meteoric_iron/knife")){
                choose(c,id);int[] cell={-1};c.runOnClient(mc->{var source=row(id);var recipe=RecipeCatalog.resolve(P+id,source,true);cell[0]=RecipeLayout.cells(source,0,recipe.materials()).stream().filter(i->recipe.materials().get(i.ingredient()).items().stream().anyMatch(item->item.endsWith("_head")||item.endsWith("_blade"))).findFirst().orElseThrow().slot();});click(c,cell[0],null);selected(c,id);c.runOnClient(mc->check(((Deque<?>)field(book(),"history")).isEmpty(),"Hearth-only material cannot navigate"));c.takeScreenshot("285-hearth-only-blocked-"+id.replace('/','-'));
            }
            choose(c,"stone_axe");c.runOnClient(mc->{var box=(Checkbox)field(book(),"craftable");box.onPress(new MouseButtonEvent(0,0,new MouseButtonInfo(1,0)));check(box.selected(),"Craftable filter starts enabled");});click(c,5,"rope");selected(c,"rope");c.runOnClient(mc->check(!(boolean)field(book(),"craftableOnly")&&!((Checkbox)field(book(),"craftable")).selected(),"Hidden unavailable target resets both filter state and actual checkbox"));c.takeScreenshot("285-unavailable-target-clears-craftable-filter");
            server.runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getInventory().isEmpty()&&p.inventoryMenu.getCraftSlots().isEmpty()&&p.inventoryMenu.getCarried().isEmpty(),"Unavailable navigation never creates/consumes items");p.getInventory().add(new ItemStack(ModItems.PLANT_FIBER,3));p.inventoryMenu.broadcastChanges();});c.waitTicks(25);
            choose(c,"stone_spear");click(c,2,"rope");selected(c,"rope");c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.ROPE));c.takeScreenshot("285-linked-recipe-server-autofill-and-result");
            c.runOnClient(mc->{var origin=(ContainerScreenAccessor)mc.gui.screen();var slot=mc.player.inventoryMenu.getResultSlot();var e=new MouseButtonEvent(origin.primitive$getLeft()+slot.x+8,origin.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));mc.gui.screen().mouseClicked(e,false);mc.gui.screen().mouseReleased(e);});c.waitFor(mc->mc.player.inventoryMenu.getCarried().is(ModItems.ROPE));
            server.runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.inventoryMenu.getCarried().getCount()==1&&p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().isEmpty(),"Actual C2S consumes three fibers, yields one rope");});close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(ModItems.ROPE)).mapToInt(ItemStack::getCount).sum()==1,"Disk reopen preserves result");});inventory(c);choose(c,"stone_axe");click(c,5,"rope");selected(c,"rope");c.takeScreenshot("285-navigation-and-crafted-rope-after-disk-reopen");close(c);
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader enabled");}catch(Exception e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("RECIPE_NAVIGATION285_CLIENT_OK mainGrid=true targetPage=true handOnly=true recursive=true backFilters=true noInvalidNavigationMutation=true actualC2SCraft=true realDiskReopen=true");
    }
}
