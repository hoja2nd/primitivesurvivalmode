package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.food.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Real C2S water use, manual container clicks, both hearths, mid-heat disk reopen and eating. */
public final class Stew280ClientTest implements FabricClientGameTest {
    private static final String MIX="primitive_survival:food/stew_mix",COOK="primitive_survival:food/stew_cook";
    private static final BlockPos SMALL=new BlockPos(2,221,0),LARGE=new BlockPos(5,221,0);
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static int clientCount(net.minecraft.client.Minecraft mc,Item item){return mc.player.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void take(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(index);var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(5);}
    private static void hover(ClientGameTestContext c,int index){var point=c.computeOnClient(mc->{var b=(ContainerScreenAccessor)(Object)mc.gui.screen();var slot=mc.player.containerMenu.getSlot(index);double scale=mc.getWindow().getGuiScale();return new double[]{(b.primitive$getLeft()+slot.x+8)*scale,(b.primitive$getTop()+slot.y+8)*scale};});c.getInput().setCursorPos(point[0],point[1]);c.waitTicks(3);}
    private static void placeOne(ClientGameTestContext c,Item item,int gridSlot){c.runOnClient(mc->{
        var menu=mc.player.containerMenu;check(menu.getCarried().isEmpty(),"Manual placement starts with an empty cursor");var source=menu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getItem().is(item)).findFirst().orElseThrow();var target=menu.slots.stream().filter(s->s.container==mc.player.inventoryMenu.getCraftSlots()&&s.getContainerSlot()==gridSlot).findFirst().orElseThrow();
        mc.gameMode.handleContainerInput(menu.containerId,source.index,0,ContainerInput.PICKUP,mc.player);mc.gameMode.handleContainerInput(menu.containerId,target.index,1,ContainerInput.PICKUP,mc.player);mc.gameMode.handleContainerInput(menu.containerId,source.index,0,ContainerInput.PICKUP,mc.player);
    });c.waitTicks(3);}
    private static void inventory(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());}
    private static void openHearth(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,BlockPos at){server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));TestWorldSave save;var largeData=new AtomicReference<StewContents>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Free ingredient stew280");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();for(int x=-5;x<=9;x++)for(int z=-4;z<=5;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<=225;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}p.level().setBlock(new BlockPos(-1,221,0),Blocks.WATER.defaultBlockState(),2);p.teleportTo(.5,221,.5);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.FIRED_BOWL,2));for(var at:new BlockPos[]{SMALL,LARGE}){p.level().setBlock(at,Facilities.BLOCKS[at==SMALL?Facilities.SMALL:Facilities.LARGE].defaultBlockState(),3);be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,8));}p.inventoryMenu.broadcastChanges();});c.waitTicks(12);c.getInput().lookAt(new BlockPos(-1,221,0));c.waitTicks(2);
            c.getInput().pressMouse(3);c.waitFor(mc->clientCount(mc,Stews.WATER_BOWL)==1);c.waitTicks(6);c.getInput().pressMouse(3);c.waitFor(mc->clientCount(mc,Stews.WATER_BOWL)==2);server.accept(p->check(count(p,ModItems.FIRED_BOWL)==0&&count(p,Stews.WATER_BOWL)==2&&p.level().getBlockState(new BlockPos(-1,221,0)).is(Blocks.WATER),"Actual source-water right clicks transform exactly two fired bowls without consuming the water block"));c.takeScreenshot("280-water-filled-fired-clay-bowls");
            server.accept(p->{p.getInventory().add(new ItemStack(Stews.GRILLED.get("cooked_tropical_fish"),2));p.inventoryMenu.broadcastChanges();});inventory(c);c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(MIX));c.waitFor(mc->mc.player.inventoryMenu.getSlot(0).getItem().is(Stews.STEW));hover(c,0);c.takeScreenshot("280-one-ingredient-book-autofill");take(c,0);close(c);
            openHearth(c,server,SMALL);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(COOK));c.waitTicks(6);c.takeScreenshot("280-small-hearth-uncooked-stew");world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),SMALL).getItem(9).is(Stews.STEW));hover(c,9);c.takeScreenshot("280-small-hearth-cooked-stew-tooltip");take(c,9);close(c);
            var foods=List.of(Items.BEEF,Items.COOKED_BEEF,BrewingItems.GINSENG,Stews.GRILLED.get("roasted_chili"),Items.BROWN_MUSHROOM,Items.HONEY_BOTTLE,Minerals.HALITE,BrewingItems.EMMER);
            server.accept(p->{for(var item:foods)check(p.getInventory().add(new ItemStack(item,2)),"Fixture ingredients fit");p.inventoryMenu.broadcastChanges();});inventory(c);placeOne(c,Stews.WATER_BOWL,4);int[] around={8,0,6,2,7,1,5,3};for(int i=0;i<8;i++)placeOne(c,foods.get(i),around[i]);c.waitFor(mc->mc.player.inventoryMenu.getSlot(0).getItem().has(ModComponents.STEW)&&mc.player.inventoryMenu.getSlot(0).getItem().get(ModComponents.STEW).portions()==8);
            server.accept(p->{var preview=p.inventoryMenu.getResultSlot().getItem();largeData.set(preview.get(ModComponents.STEW));check(!largeData.get().cooked()&&largeData.get().ingredients().size()==8,"Server infers the actual arbitrary eight-cell raw/cooked/herb mix");});hover(c,0);c.takeScreenshot("280-eight-freely-placed-ingredients-preview");take(c,0);close(c);server.accept(p->check(count(p,Items.GLASS_BOTTLE)==1,"Actual native craft click retains the consumed honey bottle"));
            openHearth(c,server,LARGE);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(COOK));c.waitTicks(28);server.accept(p->check(be(p,LARGE).progress>0&&be(p,LARGE).progress<200&&be(p,LARGE).getItem(4).get(ModComponents.STEW).equals(largeData.get()),"Real large-hearth heating is in progress with the exact eight-ingredient data"));c.takeScreenshot("280-large-hearth-mid-heat-before-save");close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));server.accept(p->check(be(p,LARGE).selected.equals(COOK)&&be(p,LARGE).progress>0&&be(p,LARGE).getItem(4).get(ModComponents.STEW).equals(largeData.get()),"Actual disk reopen retains in-progress selected recipe, heat and every ingredient/effect"));
            openHearth(c,server,LARGE);world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),LARGE).getItem(9).has(ModComponents.STEW));hover(c,9);c.takeScreenshot("280-eight-ingredient-stew-after-disk-reopen");take(c,9);close(c);
            server.accept(p->{int slot=-1;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).has(ModComponents.STEW)&&p.getInventory().getItem(i).get(ModComponents.STEW).equals(largeData.get().heated())){slot=i;break;}check(slot>=0,"The heated eight-ingredient stew was collected intact");var dish=p.getInventory().getItem(slot);var held=p.getMainHandItem();p.getInventory().setItem(slot,held);p.setItemInHand(InteractionHand.MAIN_HAND,dish);p.removeAllEffects();p.getFoodData().setFoodLevel(0);p.getFoodData().setSaturation(0);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().has(ModComponents.STEW)&&mc.player.getMainHandItem().get(ModComponents.STEW).portions()==8);c.getInput().lookAt(0,0);c.getInput().holdMouse(3);world.getServer().waitFor(s->world.getConnection().getServerPlayer().getMainHandItem().is(ModItems.FIRED_BOWL));c.getInput().releaseMouse(3);
            server.accept(p->{var data=largeData.get();check(p.getFoodData().getFoodLevel()==data.nutrition()&&Math.abs(p.getFoodData().getSaturationLevel()-Math.min(data.nutrition(),data.saturation()))<.05,"Real timed eating restores the saved recovery through native hunger rules");for(var e:data.herbs().effects()){var effect=p.getEffect(BrewingEffects.effect(e.id()));check(effect!=null&&effect.getAmplifier()==e.amplifier()&&effect.getDuration()>0&&effect.getDuration()<=e.ticks(),"Actual C2S eating applies only the saved weak herbal effects");}});c.takeScreenshot("280-native-eating-effects-and-empty-fired-bowl");
            // Raw eggs are food; the original throwing action remains available while sneaking.
            server.accept(p->{p.removeAllEffects();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.EGG,2));p.getFoodData().setFoodLevel(0);p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.getInput().holdMouse(3);world.getServer().waitFor(s->world.getConnection().getServerPlayer().getMainHandItem().getCount()==1);c.getInput().releaseMouse(3);server.accept(p->check(p.getMainHandItem().is(Items.EGG)&&p.getFoodData().getFoodLevel()==2,"Actual normal right-click eats one raw egg rather than throwing it"));c.getInput().holdShift();c.waitTicks(3);c.getInput().pressMouse(3);c.waitTicks(4);c.getInput().releaseShift();server.accept(p->check(!p.getMainHandItem().is(Items.EGG),"Sneaking still invokes the unchanged native egg throw"));
            var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");mc.options.languageCode="ko_kr";reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.runOnClient(mc->{check(new ItemStack(Items.SWEET_BERRIES).getHoverName().getString().equals("달콤 베리"),"Actual merged Korean name: sweet berries");check(new ItemStack(Items.GLOW_BERRIES).getHoverName().getString().equals("발광 베리"),"Actual merged Korean name: glow berries");check(new ItemStack(Items.SEA_PICKLE).getHoverName().getString().equals("해삼"),"Actual merged Korean name: sea cucumber");});
            server.accept(p->{p.getInventory().add(new ItemStack(Items.SWEET_BERRIES));p.getInventory().add(new ItemStack(Items.GLOW_BERRIES));p.getInventory().add(new ItemStack(Items.SEA_PICKLE));p.inventoryMenu.broadcastChanges();});inventory(c);c.waitTicks(4);c.takeScreenshot("280-korean-localization-and-cooking-icons-after-reload");close(c);
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader pack actually active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("STEW280_CLIENT_OK realWaterUse2=true oneAndEightIngredients=true actualManualPackets=true rawCookedMixed=true honeyRemainder=true bothHearths=true midHeatDiskReopen=true actualTimedEating=true nativeEmptyBowl=true weakerHerbs=true rawEggEatAndSneakThrow=true actualKoreanNames3=true reload=true");
    }
}
