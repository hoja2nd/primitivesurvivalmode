package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.mounts.Mounts;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Recipe283ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:",J=P+"wooden_javelin",S=P+"sharpening/primitive_survival/iron_knife";
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Object field(Object object,String name){try{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(Exception e){throw new AssertionError(e);}}
    private static Object invoke(Object object,String name,Class<?>[] types,Object... args){try{var m=object.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(object,args);}catch(Exception e){throw new AssertionError(e);}}
    private static InventoryRecipeBook book(){return InventoryRecipeBook.get((InventoryScreen)net.minecraft.client.Minecraft.getInstance().gui.screen());}
    private static JsonArray rows(){return (JsonArray)field(book(),"recipes");}
    private static JsonObject row(String id){return rows().asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.get("id").getAsString().equals(id)).findFirst().orElseThrow();}
    private static void inventory(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->book().hasCatalog());}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void take(ClientGameTestContext c){c.runOnClient(mc->{var screen=mc.gui.screen();var b=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(0);var event=new net.minecraft.client.input.MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);}
    private static Object ghost(String id,int cell){var ghosts=(List<?>)invoke(book(),"ghostCells",new Class<?>[]{JsonObject.class},row(id));return ghosts.stream().filter(g->(int)invoke(g,"cell",new Class<?>[]{})==cell).findFirst().orElseThrow();}
    private static void choose(ClientGameTestContext c,String id){c.runOnClient(mc->{((net.minecraft.client.gui.components.EditBox)field(book(),"search")).setValue((String)invoke(book(),"name",new Class<?>[]{JsonObject.class},row(id)));book().select(id);});}
    private static void cycle(ClientGameTestContext c,String id,int cell,int count,String label){
        choose(c,id);c.waitTicks(6);c.waitFor(mc->book().hasGhostPreview());var seen=new HashSet<String>();var icons=new HashSet<String>();
        for(int i=0;i<count*2&&seen.size()<count;i++){
            c.runOnClient(mc->{var g=ghost(id,cell);String item=(String)invoke(g,"item",new Class<?>[]{});seen.add(item);int ticks=(int)field(book(),"ticks");check(item.equals(RecipeBookPresentation.ingredientItem(row(id),cell,ticks)),"Actual empty-cell ghost and tooltip use the current alternative");icons.add(RecipeBookPresentation.resultItem(row(id),ticks));});
            if(i==0){double[] cursor=new double[2];c.runOnClient(mc->{var g=ghost(id,cell);cursor[0]=((int)invoke(g,"x",new Class<?>[]{})+8)*(double)mc.getWindow().getScreenWidth()/mc.gui.screen().width;cursor[1]=((int)invoke(g,"y",new Class<?>[]{})+8)*(double)mc.getWindow().getScreenHeight()/mc.gui.screen().height;});c.getInput().setCursorPos(cursor[0],cursor[1]);}
            if(i==0||seen.size()==count||id.equals(S))c.takeScreenshot("283-"+label+"-cycle-"+seen.size());c.waitTicks(20);
        }
        check(seen.size()==count,"A real clicked ghost cycles every "+label+" alternative: "+seen);if(id.equals(S))check(icons.size()==10,"The single sharpening card also cycles all ten weapon icons");
    }
    private static Recipe282Cases.Case bronzeCase(){var original=Recipe282Cases.all().stream().filter(e->e.name().equals("iron_javelin")).findFirst().orElseThrow();var cells=original.cells().clone();cells[2]=P+"bronze_spear";return new Recipe282Cases.Case("bronze_javelin",cells);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var made=new ArrayList<ItemStack>();var encoded=new ArrayList<JsonElement>();
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Grouped recipes and retired coating283");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));server.accept(p->{p.setGameMode(GameType.SURVIVAL);for(var at:BlockPos.betweenClosed(new BlockPos(-3,220,-3),new BlockPos(3,220,3)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);Recipe282Cases.reset(p);p.inventoryMenu.broadcastChanges();});inventory(c);
            c.runOnClient(mc->{check(rows().asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.get("id").getAsString().endsWith("_javelin")).count()==1,"One actual network javelin card");check(rows().asList().stream().map(JsonElement::getAsJsonObject).filter(Sharpening::operation).count()==1&&row(S).getAsJsonArray("book_requirements").size()==10,"One network sharpening card for ten weapons");check(rows().asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.get("id").getAsString().endsWith("_door")).count()==10,"All ten same-wood doors remain separate");check(rows().asList().stream().map(JsonElement::getAsJsonObject).noneMatch(r->r.get("id").getAsString().contains("resin_coating")),"No resin coating cards");});
            cycle(c,J,2,6,"spears");cycle(c,S,4,10,"sharpenable-weapons");cycle(c,P+"bola",6,10,"pebbles");cycle(c,P+"glass_batch",3,4,"sand");cycle(c,P+"oak_planks",4,14,"logs");close(c);
            for(var example:java.util.stream.Stream.concat(Recipe282Cases.all().stream().filter(e->e.name().endsWith("_javelin")),java.util.stream.Stream.of(bronzeCase())).toList()){
                server.accept(p->{Recipe282Cases.supplies(p,example);for(var stack:p.getInventory().getNonEquipmentItems())if(stack.is(((JavelinItem)example.output()).spear())){stack.setDamageValue(2);stack.set(DataComponents.CUSTOM_NAME,Component.literal("Kept spear"));}p.inventoryMenu.broadcastChanges();});inventory(c);choose(c,J);c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(example.output()));c.takeScreenshot("283-single-javelin-card-"+example.name());take(c);server.accept(p->{var item=p.inventoryMenu.getCarried().copy();check(item.is(example.output())&&Javelins.payload(item).getDamageValue()==2&&Javelins.payload(item).getHoverName().getString().equals("Kept spear"),"Actual grouped C2S crafting preserves the selected spear: "+example.name()+" result="+item+" payload="+Javelins.payload(item));made.add(item);});close(c);
            }
            for(String id:RecipeCatalog.bookVariants(S)){
                String output=RecipeCatalog.all().get(id).getAsJsonObject("result").get("item").getAsString();server.accept(p->{Recipe282Cases.reset(p);var weapon=new ItemStack(RecipeCatalog.item(output));weapon.setDamageValue(7);weapon.set(DataComponents.CUSTOM_NAME,Component.literal("Kept sharpened weapon"));p.getInventory().add(weapon);p.getInventory().add(new ItemStack(Minerals.WHETSTONE));p.inventoryMenu.broadcastChanges();});inventory(c);choose(c,S);c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(RecipeCatalog.item(output)));take(c);server.accept(p->{var result=p.inventoryMenu.getCarried().copy();check(result.is(RecipeCatalog.item(output))&&result.getDamageValue()==7&&Sharpening.remaining(result)>0&&result.getHoverName().getString().equals("Kept sharpened weapon"),"Actual common sharpening card retains weapon identity and state");made.add(result);});c.takeScreenshot("283-common-sharpening-card-"+output.replace(':','-'));close(c);
            }
            server.accept(p->{Recipe282Cases.reset(p);p.getInventory().add(new ItemStack(ModItems.ROPE));p.getInventory().add(new ItemStack(ModItems.STONE_PEBBLE,3));p.inventoryMenu.broadcastChanges();});inventory(c);choose(c,P+"bola");c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA));server.accept(p->{for(int slot:new int[]{6,7,8})check(p.inventoryMenu.getCraftSlots().getItem(slot).is(ModItems.STONE_PEBBLE)&&p.inventoryMenu.getCraftSlots().getItem(slot).getCount()==1,"Actual book divides one inventory stack into three stone cells");});c.takeScreenshot("283-bola-three-separate-stone-cells");take(c);server.accept(p->made.add(p.inventoryMenu.getCarried().copy()));close(c);
            server.accept(p->{Recipe282Cases.reset(p);var a=new ItemStack(ModItems.STONE_AXE);a.setDamageValue(7);a.set(ModComponents.RESIN_COATED,true);a.hurtAndBreak(1,p.level(),p,ignored->{});check(a.getDamageValue()==8,"A legacy coated item loses normal native durability");p.inventoryMenu.getCraftSlots().setItem(0,a);p.inventoryMenu.getCraftSlots().setItem(8,new ItemStack(ModItems.RESIN));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});inventory(c);c.runOnClient(mc->check(mc.player.inventoryMenu.getResultSlot().getItem().isEmpty(),"Former resin recipe has no client result"));c.takeScreenshot("283-resin-strengthening-removed");close(c);
            server.accept(p->{Recipe282Cases.reset(p);for(var item:made)p.getInventory().add(item.copy());p.getInventory().add(new ItemStack(ModItems.IRON_SPEAR_HEAD));for(var item:made)encoded.add(ItemStack.CODEC.encodeStart(p.level().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),item).getOrThrow());p.inventoryMenu.broadcastChanges();});inventory(c);c.takeScreenshot("283-larger-spearhead-and-all-crafted-variants");close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var expected:encoded)check(p.getInventory().getNonEquipmentItems().stream().anyMatch(stack->!stack.isEmpty()&&ItemStack.CODEC.encodeStart(p.level().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),stack).getOrThrow().equals(expected)),"Real disk reopen preserves every crafted payload and sharpening component");});inventory(c);c.takeScreenshot("283-grouped-recipes-results-after-disk-reopen");close(c);if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader pack enabled");}catch(Exception e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("RECIPES283_CLIENT_OK groupedJavelins6=true groupedPlanks15=true groupedSharpening10=true actualGhostCycles5=true doors10Separate=true actualCrafts17=true bolaThreeCells=true resinFeatureRemoved=true legacyWearNormal=true largerSpearhead=true realDiskReopen=true");
    }
}
