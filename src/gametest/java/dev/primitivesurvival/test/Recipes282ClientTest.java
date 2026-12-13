package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.Campfires;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Recipes282ClientTest implements FabricClientGameTest {
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void take(ClientGameTestContext c){c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(0);var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);}
    private static void placeOne(ClientGameTestContext c,String id,int cell){c.runOnClient(mc->{var menu=mc.player.containerMenu;var item=RecipeCatalog.item(id);var source=menu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getItem().is(item)).findFirst().orElseThrow();var target=menu.slots.stream().filter(s->s.container==mc.player.inventoryMenu.getCraftSlots()&&s.getContainerSlot()==cell).findFirst().orElseThrow();check(menu.getCarried().isEmpty(),"Manual source starts with an empty cursor");mc.gameMode.handleContainerInput(menu.containerId,source.index,0,ContainerInput.PICKUP,mc.player);mc.gameMode.handleContainerInput(menu.containerId,target.index,1,ContainerInput.PICKUP,mc.player);mc.gameMode.handleContainerInput(menu.containerId,source.index,0,ContainerInput.PICKUP,mc.player);});c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var results=new ArrayList<ItemStack>();var serialized=new ArrayList<com.google.gson.JsonElement>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Requested recipe photographs282");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);});
            var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");mc.options.languageCode="ko_kr";reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.runOnClient(mc->check(new ItemStack(Campfires.ITEM).getHoverName().getString().equals("모닥불"),"The actual campfire item name is Korean"));
            for(var example:Recipe282Cases.all()){
                server.accept(p->Recipe282Cases.supplies(p,example));c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
                if(Set.of("clay_pot","archery/stone_arrow").contains(example.name())){
                    for(int i=0;i<9;i++)if(!example.cells()[i].isEmpty())placeOne(c,example.cells()[i],i);
                }else{c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(example.id()));c.waitTicks(8);}
                c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(example.output()));server.accept(p->check(Recipe282Cases.matches(p,example),"Actual server grid exactly matches photograph: "+example.name()));c.takeScreenshot("282-"+example.name().replace('/','-')+"-requested-layout");take(c);close(c);
                server.accept(p->{var output=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(example.output())).findFirst().orElseThrow();check(output.getCount()==1&&p.inventoryMenu.getCraftSlots().isEmpty(),"Real native result click consumes the screenshot once");results.add(output.copy());});
            }
            server.accept(p->{Recipe282Cases.reset(p);var ops=p.level().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);for(var result:results){check(p.getInventory().add(result.copy()),"All actual results fit for saving");serialized.add(ItemStack.CODEC.encodeStart(ops,result).getOrThrow());}p.inventoryMenu.broadcastChanges();});c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("282-all-actual-crafted-results");close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var ops=p.level().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);for(int i=0;i<results.size();i++){var result=results.get(i);var actual=p.getInventory().getNonEquipmentItems().stream().filter(stack->stack.is(result.getItem())).findFirst().orElse(ItemStack.EMPTY);check(ItemStack.CODEC.encodeStart(ops,actual).getOrThrow().equals(serialized.get(i)),"Actual persistent item data and spear payload survive disk reopen: "+result);}});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("282-crafted-results-after-disk-reopen");close(c);
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shaders actually enabled");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("RECIPES282_CLIENT_OK screenshotLayouts16=true realC2SManualPotAndArrow=true actualBook14=true mixedPlanks3=true obsidianTools=true javelinPayloads5=true actualCraftClicks16=true actualKoreanCampfire=true diskReopen16=true");
    }
}
