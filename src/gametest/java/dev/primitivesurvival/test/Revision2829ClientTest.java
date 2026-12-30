package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.tutorial.*;
import dev.primitivesurvival.fire.*;
import java.nio.file.*;
import com.google.gson.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl;
import net.minecraft.client.gui.components.toasts.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;

public final class Revision2829ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);}
    private static void warp(ClientGameTestContext c,TestSingleplayerContext world,double x,double z){world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(x,-60,z);p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);});c.waitTicks(8);}
    private static void use(ClientGameTestContext c,BlockPos at){c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));c.waitTicks(5);}
    private static void move(ClientGameTestContext c,int slot){c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(5);}
    private static JsonArray rows(ClientGameTestContext c){return c.computeOnClient(mc->{try{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var field=InventoryRecipeBook.class.getDeclaredField("recipes");field.setAccessible(true);return ((JsonArray)field.get(InventoryRecipeBook.get(screen))).deepCopy();}catch(ReflectiveOperationException e){throw new RuntimeException(e);}});}
    private static void book(ClientGameTestContext c,int room){
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
        var list=rows(c);for(var e:list)check(TutorialLessons.recipeVisible(room,e.getAsJsonObject().get("id").getAsString()),"Only current-topic recipes are sent to the real client");
    }
    private static void craft(ClientGameTestContext c,TestSingleplayerContext world,String id,Item output){
        int before=world.getServer().computeOnServer(s->world.getConnection().getServerPlayer().getInventory().countItem(output));
        c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(id));c.waitTicks(6);
        c.runOnClient(mc->{var request=RecipeBookPackets.message(mc.player.inventoryMenu);request.addProperty("craft",true);request.addProperty("count",1);request.addProperty("quick_move",true);InventoryRecipeBook.request(request);});
        world.getServer().waitFor(s->world.getConnection().getServerPlayer().getInventory().countItem(output)>before);c.waitTicks(4);
    }
    private static void collect(ClientGameTestContext c,TestSingleplayerContext world,int room,int slots){
        int b=room*24;warp(c,world,b+3.5,.5);use(c,new BlockPos(b+3,-60,3));c.waitFor(mc->mc.player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu);
        for(int i=0;i<slots;i++)move(c,i);close(c);
    }
    private static void submit(ClientGameTestContext c,TestSingleplayerContext world,TutorialLessons.Lesson lesson,Item goal){
        warp(c,world,lesson.base()+19.5,1.5);use(c,lesson.barrel());c.waitFor(mc->mc.player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu);
        int slot=c.computeOnClient(mc->{for(int i=27;i<mc.player.containerMenu.slots.size();i++)if(mc.player.containerMenu.getSlot(i).getItem().is(goal))return i;return -1;});check(slot>=0,"Player owns the submitted result");move(c,slot);close(c);c.waitTicks(5);
        world.getServer().runOnServer(s->{check(!s.overworld().getBlockState(lesson.door()).getValue(DoorBlock.OPEN),"A result alone cannot open the door");check(lesson.ready((Container)s.overworld().getBlockEntity(lesson.barrel())),"The real barrel contains the result");});
        c.waitFor(mc->lesson.submitted(mc.level));
    }
    private static void step(ClientGameTestContext c,TestSingleplayerContext world,TutorialLessons.Lesson lesson){
        warp(c,world,lesson.plate().getX()+.5,.5);world.getServer().waitFor(s->s.overworld().getBlockState(lesson.door()).getValue(DoorBlock.OPEN));
        c.waitFor(mc->lesson.completed(mc.level));c.waitTicks(15);
        check(c.computeOnClient(mc->{var toast=mc.gui.toastManager().getToast(TutorialToast.class,TutorialWorldGuide.class);return toast==null||toast.getWantedVisibility()==Toast.Visibility.HIDE;}),"Completing the task removes the native task notice");
    }
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        var directory=c.computeOnClient(mc->{check(mc.level==null,"No automatic entry");return mc.gameDirectory.toPath().resolve("saves/"+TutorialLessons.FOLDER);});check(Files.isRegularFile(directory.resolve("level.dat")),"Complete room save was automatically installed");
        c.setScreen(()->new SelectWorldScreen(new TitleScreen()));c.waitTicks(25);c.takeScreenshot("2829-room-world-is-optional");var save=new TestWorldSaveImpl(c,directory);
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{
                var w=s.overworld();check(w.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource,"Flat map base is retained");
                for(var lesson:TutorialLessons.ALL){check(w.getBlockState(lesson.door()).is(Blocks.IRON_DOOR)&&!w.getBlockState(lesson.door()).getValue(DoorBlock.OPEN),"All eight exit doors start closed");check(w.getBlockEntity(lesson.barrel()) instanceof Container,"Native submission barrel exists");check(w.getBlockState(new BlockPos(lesson.base()+10,-54,0)).is(Blocks.OAK_PLANKS),"Every topic has a real roof");}
                for(int x=0;x<192;x++)for(int z=-7;z<=7;z++)for(int y=-60;y<=-54;y++)check(!(w.getBlockState(new BlockPos(x,y,z)).getBlock() instanceof SignBlock),"No sign instructions remain anywhere in the course");
                check(TutorialRooms.context(world.getConnection().getServerPlayer())==0,"The first room activates server recipe filtering: context="+TutorialRooms.context(world.getConnection().getServerPlayer())+" pos="+world.getConnection().getServerPlayer().position()+" root="+s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
            });c.getInput().lookAt(-90,0);c.waitFor(mc->mc.gui.toastManager().getToast(TutorialToast.class,TutorialWorldGuide.class)!=null);c.waitTicks(60);c.takeScreenshot("2829-first-enclosed-room-native-task-only");
            c.runOnClient(mc->{var toast=mc.gui.toastManager().getToast(TutorialToast.class,TutorialWorldGuide.class);toast.update(mc.gui.toastManager(),15000);check(toast.getWantedVisibility()==Toast.Visibility.SHOW,"The task notice does not expire after fifteen seconds");});
            collect(c,world,0,4);book(c,0);check(rows(c).asList().stream().anyMatch(e->e.getAsJsonObject().get("id").getAsString().equals("primitive_survival:stone_axe")),"Axe recipe is visible");c.takeScreenshot("2829-tool-room-only-required-recipes");
            craft(c,world,"primitive_survival:rope",ModItems.ROPE);craft(c,world,"primitive_survival:rope",ModItems.ROPE);craft(c,world,"primitive_survival:chert_flakes",ModItems.CHERT_FLAKE);craft(c,world,"primitive_survival:stone_knife",ModItems.STONE_KNIFE);craft(c,world,"primitive_survival:stone_axe",ModItems.STONE_AXE);close(c);
            var first=TutorialLessons.ALL.getFirst();warp(c,world,20.5,.5);c.waitTicks(8);world.getServer().runOnServer(s->check(!s.overworld().getBlockState(first.door()).getValue(DoorBlock.OPEN),"Pressing a plate without submitting a result cannot open the door"));warp(c,world,19.5,1.5);
            world.getServer().runOnServer(s->{var box=(Container)s.overworld().getBlockEntity(first.barrel());box.setItem(0,new ItemStack(Items.DIRT));});warp(c,world,20.5,.5);c.waitTicks(6);world.getServer().runOnServer(s->{check(!s.overworld().getBlockState(first.door()).getValue(DoorBlock.OPEN),"Wrong items plus a real plate press are rejected");((Container)s.overworld().getBlockEntity(first.barrel())).clearContent();});
            submit(c,world,first,ModItems.STONE_AXE);c.takeScreenshot("2829-valid-result-still-requires-pressure-plate");
            world.getServer().runOnServer(s->s.overworld().setBlock(first.plate(),Blocks.STONE_PRESSURE_PLATE.defaultBlockState().setValue(BlockStateProperties.POWERED,true),3));c.waitTicks(4);world.getServer().runOnServer(s->check(!s.overworld().getBlockState(first.door()).getValue(DoorBlock.OPEN),"Powered block state without a nearby standing player cannot complete a room"));step(c,world,first);c.takeScreenshot("2829-first-door-open-task-notice-removed");
            c.getInput().lookAt(-90,0);c.getInput().holdKey(o->o.keyUp);try{c.waitFor(mc->mc.player.getX()>24.2,160);}finally{c.getInput().releaseKey(o->o.keyUp);}book(c,1);c.takeScreenshot("2829-next-room-fire-recipes-only");close(c);
            collect(c,world,1,8);book(c,1);craft(c,world,"primitive_survival:ember",ModItems.EMBER);craft(c,world,"primitive_survival:torch",Torches.ITEM);close(c);submit(c,world,TutorialLessons.ALL.get(1),Torches.ITEM);step(c,world,TutorialLessons.ALL.get(1));
            // Remaining submissions are controlled server fixtures; the first two rooms craft real C2S results.
            for(int index=2;index<8;index++){
                var lesson=TutorialLessons.ALL.get(index);warp(c,world,lesson.base()+5.5,.5);book(c,index);c.takeScreenshot("2829-topic-"+index+"-filtered-recipes");if(index==7)check(rows(c).isEmpty(),"The trading room has no unrelated crafting recipes");close(c);
                if(index==2||index==3){world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();});warp(c,world,lesson.base()+9.5,-.5);use(c,new BlockPos(lesson.base()+9,-60,-3));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);for(var row:rows(c))check(TutorialLessons.recipeVisible(lesson.index(),row.getAsJsonObject().get("id").getAsString()),"Facility recipe lists obey the same room restriction");check(!rows(c).isEmpty(),"Cooking/smelting task recipe exists");c.takeScreenshot("2829-topic-"+index+"-facility-filter");close(c);}
                var goal=BuiltInRegistries.ITEM.getValue(Identifier.parse(lesson.result()));world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var result=new ItemStack(goal);if(lesson.state().equals("lit_lamp"))result=Lanterns.ignite(Lanterns.refill(result,LightingClock.now()),LightingClock.now());p.getInventory().setItem(9,result);p.inventoryMenu.broadcastChanges();});
                submit(c,world,lesson,goal);step(c,world,lesson);
            }
            c.takeScreenshot("2829-last-door-open-without-completion-notification");
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var data=s.overworld().getDataStorage().computeIfAbsent(TutorialRooms.TYPE);for(var lesson:TutorialLessons.ALL)check(data.completed(lesson.index())&&s.overworld().getBlockState(lesson.door()).getValue(DoorBlock.OPEN),"Completed rooms stay open after native disk reopen");});c.waitTicks(25);check(c.computeOnClient(mc->mc.gui.toastManager().getToast(TutorialToast.class,TutorialWorldGuide.class)==null),"Completed tasks do not reappear after reconnect");c.takeScreenshot("2829-completion-saved-and-native-notice-absent");}
        try(var ordinary=c.worldBuilder().adjustSettings(ui->ui.setName("Ordinary catalog unchanged2829")).create()){ordinary.getConnection().waitForChunksRender();ordinary.getServer().runOnServer(s->{var p=ordinary.getConnection().getServerPlayer();check(TutorialRooms.context(p)==TutorialLessons.NORMAL&&RecipeKnowledge.known(p).contains("primitive_survival:brewing/prepare_beer_pot")&&RecipeKnowledge.known(p).contains("primitive_survival:stone_axe"),"Ordinary worlds retain both topic catalogs");});c.waitTicks(15);check(c.computeOnClient(mc->mc.gui.toastManager().getToast(TutorialToast.class,TutorialWorldGuide.class)==null),"No room task UI in normal worlds");}
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2829_CLIENT_OK rooms8=true noSigns=true persistentNativeTasks=true removeOnComplete=true actualCraftRooms2=true validBarrelAndRealPlate=true rejectEmptyWrongRemotePowered=true allTopicRecipesFiltered=true facilityRecipesFiltered=true doorsPersistAfterReopen=true ordinaryWorldUnchanged=true");
    }
}
