package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;

/** Received server catalogs, actual recipe-button packets, timed processing and disk reopen. */
public final class RecipeCleanupClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static JsonArray received(AbstractContainerScreen<?> screen){
        try {var f=InventoryRecipeBook.class.getDeclaredField("recipes");f.setAccessible(true);return ((JsonArray)f.get(InventoryRecipeBook.get(screen))).deepCopy();}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static List<String> ids(JsonArray rows){return rows.asList().stream().map(v->v.getAsJsonObject().get("id").getAsString()).toList();}
    private static void record(String name,JsonArray rows){try{java.nio.file.Files.writeString(java.nio.file.Path.of("recipe-cleanup-"+name+".json"),new GsonBuilder().setPrettyPrinting().create().toJson(rows));}catch(java.io.IOException e){throw new AssertionError(e);}}
    private static void search(ClientGameTestContext c,String value){c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue(value));}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    private static void take(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var slot=screen.getMenu().getSlot(index);var b=(ContainerScreenAccessor)screen;var e=new MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var small=new AtomicReference<BlockPos>();var large=new AtomicReference<BlockPos>();var original=new AtomicReference<List<String>>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Recipe cleanup survival");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);p.setAttached(RecipeKnowledge.KNOWN,Set.copyOf(RecipeCatalog.all().keySet()));p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
            c.runOnClient(mc->{var rows=received((InventoryScreen)mc.gui.screen());var sharp=rows.asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.has("operation")&&r.get("operation").getAsString().equals("sharpen")).toList();
                check(sharp.size()==1&&sharp.getFirst().getAsJsonArray("book_requirements").size()==10,"Actual book groups all ten supported sharpening tools");var outputs=sharp.getFirst().getAsJsonArray("book_requirements").asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).map(r->r.getAsJsonObject("result").get("item").getAsString()).toList();check(outputs.containsAll(List.of("minecraft:iron_axe","minecraft:iron_spear")),"Integrated native-ID iron tools remain");check(outputs.stream().allMatch(v->!v.contains("netherite")&&(v.startsWith(P)||v.equals("minecraft:iron_axe")||v.equals("minecraft:iron_spear"))),"No unrelated native tools in actual received book");record("hand",rows);});
            search(c,"단검");c.takeScreenshot("supported-daggers-and-sharpening-only");close(c);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();small.set(p.blockPosition().offset(1,0,0));large.set(small.get().offset(2,0,0));
                for(var at:List.of(small.get(),large.get())){p.level().setBlock(at,Facilities.BLOCKS[at.equals(small.get())?Facilities.SMALL:Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)p.level().getBlockEntity(at);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,8));}
                p.getInventory().setItem(0,new ItemStack(ModItems.CLAY_POT));p.getInventory().setItem(1,new ItemStack(Items.COPPER_NUGGET,9));p.inventoryMenu.broadcastChanges();p.level().getBlockState(small.get()).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(small.get()),Direction.UP,small.get(),false));});
            c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen&&screen.getMenu().station()==Facilities.SMALL&&InventoryRecipeBook.get(screen).hasCatalog());
            c.runOnClient(mc->{var rows=received((FacilityScreen)mc.gui.screen());var list=ids(rows);record("small",rows);check(list.getFirst().equals(RecipeCatalog.HEARTH_EMBER)&&list.get(1).equals(P+"fired_pot"),"Ember and pottery start the small-hearth book");check(!list.contains(P+"copper_ingot")&&!list.contains(P+"hearth/primitive_survival/large_branch_charcoal"),"Small hearth omits large-only recipes and duplicate native charcoal");});
            c.takeScreenshot("small-hearth-ember-first");search(c,ModItems.FIRED_POT.getDefaultInstance().getHoverName().getString());c.clickScreenButton(ModItems.FIRED_POT.getDefaultInstance().getHoverName().getString());
            world.getServer().waitFor(s->((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(small.get())).selected.equals(P+"fired_pot"));c.takeScreenshot("small-hearth-pottery-book-autofill");c.waitTicks(205);take(c,9);c.waitFor(mc->mc.player.containerMenu.getCarried().is(ModItems.FIRED_POT));close(c);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.level().getBlockState(large.get()).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(large.get()),Direction.UP,large.get(),false));});
            c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen&&screen.getMenu().station()==Facilities.LARGE&&InventoryRecipeBook.get(screen).hasCatalog());
            c.runOnClient(mc->{var rows=received((FacilityScreen)mc.gui.screen());var list=ids(rows);original.set(list);record("large",rows);check(list.indexOf(P+"copper_ingot")<list.indexOf(P+"bronze_helmet")&&list.indexOf(P+"bronze_helmet")+1==list.indexOf(P+"bronze_chestplate")&&list.indexOf(P+"bronze_chestplate")+1==list.indexOf(P+"bronze_greaves")&&list.indexOf(P+"bronze_greaves")+1==list.indexOf(P+"bronze_plates"),"Large hearth groups helmets, chestplates, greaves and plates in order");});
            c.takeScreenshot("large-hearth-ember-first");search(c,Items.COPPER_INGOT.getDefaultInstance().getHoverName().getString());
            // Availability distinguishes the nine owned nuggets from distinct imported ore recipes.
            c.runOnClient(mc->{var screen=mc.gui.screen();var box=screen.children().stream().filter(Checkbox.class::isInstance).map(Checkbox.class::cast).findFirst().orElseThrow();var e=new MouseButtonEvent(box.getX()+5,box.getY()+5,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});
            c.runOnClient(mc->{var screen=(FacilityScreen)mc.gui.screen();var button=screen.children().stream().filter(w->w instanceof Button b&&b.getWidth()==22&&b.getMessage().getString().equals(Items.COPPER_INGOT.getDefaultInstance().getHoverName().getString())).map(Button.class::cast).findFirst().orElseThrow();var e=new MouseButtonEvent(button.getX()+10,button.getY()+10,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});
            world.getServer().waitFor(s->((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(large.get())).selected.equals(P+"copper_ingot"));c.takeScreenshot("large-hearth-nine-nuggets-autofilled");close(c);save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(large.get());check(be.selected.equals(P+"copper_ingot"),"Selected hearth recipe survives actual disk reopen");p.level().getBlockState(large.get()).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(large.get()),Direction.UP,large.get(),false));});
            c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen&&InventoryRecipeBook.get(screen).hasCatalog());c.runOnClient(mc->check(ids(received((FacilityScreen)mc.gui.screen())).equals(original.get()),"Order and hidden duplicate filtering survive reloading the catalog from disk"));
            c.waitTicks(245);take(c,9);c.waitFor(mc->mc.player.containerMenu.getCarried().is(Items.COPPER_INGOT));c.takeScreenshot("copper-ingot-completed-after-disk-reopen");close(c);
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_RECIPE_CLEANUP_CLIENT_OK sharp10=true smallLargeOrder=true realBookPackets=true pottery=true nineNuggets=true actualDiskReopen=true");
    }
}
