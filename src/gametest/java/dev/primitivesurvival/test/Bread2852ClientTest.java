package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.bees.Honey;
import dev.primitivesurvival.brewing.BrewingItems;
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
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Bread2852ClientTest implements FabricClientGameTest {
    static final String MILL="primitive_survival:food/mill_emmer",DOUGH="primitive_survival:food/bread_dough",BAKE="primitive_survival:food/bread_bake";
    static final BlockPos SMALL=new BlockPos(2,221,0),LARGE=new BlockPos(5,221,0);
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static int count(ServerPlayer p,Item item){return p.getInventory().countItem(item);}
    static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    static void take(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=mc.gui.screen();var b=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(index);var e=new MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(5);}
    static void hover(ClientGameTestContext c,int index){var xy=c.computeOnClient(mc->{var b=(ContainerScreenAccessor)(Object)mc.gui.screen();var slot=mc.player.containerMenu.getSlot(index);double scale=mc.getWindow().getGuiScale();return new double[]{(b.primitive$getLeft()+slot.x+8)*scale,(b.primitive$getTop()+slot.y+8)*scale};});c.getInput().setCursorPos(xy[0],xy[1]);c.waitTicks(3);}
    static void inventory(ClientGameTestContext c){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());}
    static void hearth(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,BlockPos at){server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());}
    static void place(ClientGameTestContext c,Item item,int target){c.runOnClient(mc->{var menu=mc.player.containerMenu;var from=menu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getItem().is(item)).findFirst().orElseThrow();var to=menu.slots.stream().filter(s->s.container==mc.player.inventoryMenu.getCraftSlots()&&s.getContainerSlot()==target).findFirst().orElseThrow();mc.gameMode.handleContainerInput(menu.containerId,from.index,0,ContainerInput.PICKUP,mc.player);mc.gameMode.handleContainerInput(menu.containerId,to.index,1,ContainerInput.PICKUP,mc.player);mc.gameMode.handleContainerInput(menu.containerId,from.index,0,ContainerInput.PICKUP,mc.player);});c.waitTicks(3);}

    private static void campfireBread(ClientGameTestContext context, Consumer<Consumer<ServerPlayer>> server, BreadContents contents) {
        var pos = new BlockPos(0, 221, 3);
        var dough = new ItemStack(Bread.DOUGH, 2);
        dough.set(ModComponents.BREAD, contents);
        var baked = Bread.baked(dough);
        server.accept(player -> {
            player.level().setBlock(pos, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
            player.teleportTo(.5, 221, .5);
            player.setItemInHand(InteractionHand.MAIN_HAND, dough);
            player.inventoryMenu.broadcastChanges();
        });
        context.waitFor(mc -> mc.player.getMainHandItem().is(Bread.DOUGH) && mc.level.getBlockState(pos).is(Blocks.CAMPFIRE));
        Revision2838ClientTest.aim(context, Vec3.atCenterOf(pos).add(0, -.25, 0));
        context.getInput().pressMouse(3);
        context.waitFor(mc -> mc.level.getBlockEntity(pos) instanceof CampfireBlockEntity fire && fire.getItems().getFirst().is(Bread.DOUGH));
        server.accept(player -> check(player.getMainHandItem().getCount() == 1, "A real right click places one dough on the fire"));
        context.takeScreenshot("2873-bread-dough-on-native-campfire");
        context.waitFor(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
            entity -> ItemStack.matches(entity.getItem(), baked)).size() == 1, 740);
        context.takeScreenshot("2873-filled-bread-finished-on-campfire");
        PrimitiveSurvival.LOGGER.info("CAMPFIRE_BREAD_CLIENT_OK actualClick=true realTicks=true filledBreadComponents=true");
    }
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");mc.options.languageCode="ko_kr";reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var stored=new AtomicReference<BreadContents>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Emmer flour and filled bread2852");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);dev.primitivesurvival.appearance.PlayerAppearance.accept(p,dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT);p.getInventory().clearContent();for(int x=-5;x<=9;x++)for(int z=-4;z<=5;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<=225;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}p.teleportTo(.5,221,.5);for(var at:List.of(SMALL,LARGE)){p.level().setBlock(at,Facilities.BLOCKS[at==SMALL?Facilities.SMALL:Facilities.LARGE].defaultBlockState(),3);be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,8));}p.getInventory().add(new ItemStack(BrewingItems.EMMER,2));p.getInventory().add(new ItemStack(ModItems.IRON_HAMMER));p.getInventory().add(new ItemStack(Stews.WATER_BOWL,2));p.inventoryMenu.broadcastChanges();});c.waitTicks(6);
            inventory(c);for(int i=0;i<2;i++){c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(MILL));c.waitTicks(4);if(i==0){hover(c,0);c.takeScreenshot("2852-emmer-flour-hammer-recipe");}take(c,0);}server.accept(p->check(count(p,Bread.FLOUR)==2&&p.getInventory().getNonEquipmentItems().stream().anyMatch(s->s.is(ModItems.IRON_HAMMER)&&s.getDamageValue()==2),"Actual native output clicks mill two grains with two hammer wear"));
            for(int i=0;i<2;i++){c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(DOUGH));c.waitTicks(4);if(i==0){hover(c,0);c.takeScreenshot("2852-flour-water-bread-dough");}take(c,0);int expected=i+1;server.accept(p->check(count(p,ModItems.FIRED_BOWL)==expected&&java.util.stream.IntStream.range(0,9).noneMatch(slot->p.inventoryMenu.getCraftSlots().getItem(slot).is(ModItems.FIRED_BOWL)),"Every dough craft sends the bowl immediately into ordinary inventory, never a crafting cell"));}close(c);server.accept(p->check(count(p,Bread.DOUGH)==2&&count(p,ModItems.FIRED_BOWL)==2,"Two dough crafts return both empty clay bowls"));
            hearth(c,server,SMALL);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(BAKE));c.waitTicks(5);hover(c,4);c.takeScreenshot("2852-plain-dough-small-hearth");world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),SMALL).getItem(9).is(Items.BREAD));take(c,9);close(c);server.accept(p->check(p.getInventory().getNonEquipmentItems().stream().anyMatch(s->ItemStack.matches(s,new ItemStack(Items.BREAD))),"Plain dough really bakes into ordinary native bread"));
            var foods=List.of(BrewingItems.GINSENG,Minerals.HALITE,Honey.COMB,Items.COCOA_BEANS,Stews.GRILLED.get("roasted_emmer"),Items.BLUE_EGG,Items.KELP,Items.GLOW_BERRIES);
            server.accept(p->{for(var item:foods)p.getInventory().add(new ItemStack(item));p.inventoryMenu.broadcastChanges();});inventory(c);place(c,Bread.DOUGH,4);int[] slots={8,0,6,2,7,1,5,3};for(int i=0;i<8;i++)place(c,foods.get(i),slots[i]);c.waitFor(mc->mc.player.inventoryMenu.getSlot(0).getItem().has(ModComponents.BREAD)&&Bread.contents(mc.player.inventoryMenu.getSlot(0).getItem()).portions()==8);
            server.accept(p->{var s=p.inventoryMenu.getResultSlot().getItem();stored.set(Bread.contents(s));check(stored.get().nutrition()==18&&Math.abs(stored.get().saturation()-12.2F)<.001,"Eight additions include base5/6 and salt0/2 exactly");});c.runOnClient(mc->check(mc.player.inventoryMenu.getSlot(0).getItem().getHoverName().getString().equals("빵 반죽"),"Filling never changes the Korean dough name"));hover(c,0);c.takeScreenshot("2852-eight-addition-bread-dough-tooltip");take(c,0);close(c);server.accept(p->check(count(p,Honey.WAX)==1,"Honey in the real native craft returns wax"));
            hearth(c,server,LARGE);c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(BAKE));c.waitTicks(28);server.accept(p->check(be(p,LARGE).progress>0&&be(p,LARGE).progress<200&&Bread.contents(be(p,LARGE).getItem(4)).equals(stored.get()),"Filled dough retains its complete snapshot during large-hearth heating"));c.takeScreenshot("2852-filled-bread-mid-heat-before-save");close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));server.accept(p->check(be(p,LARGE).selected.equals(BAKE)&&be(p,LARGE).progress>0&&Bread.contents(be(p,LARGE).getItem(4)).equals(stored.get()),"Actual disk reopen retains in-progress heating and all dough ingredients"));hearth(c,server,LARGE);world.getServer().waitFor(s->be(world.getConnection().getServerPlayer(),LARGE).getItem(9).has(ModComponents.BREAD));c.waitFor(mc->mc.player.containerMenu.getSlot(9).getItem().is(Items.BREAD)&&mc.player.containerMenu.getSlot(9).getItem().has(ModComponents.BREAD));c.runOnClient(mc->check(mc.player.containerMenu.getSlot(9).getItem().getHoverName().getString().equals("빵"),"Baked item retains the native Korean bread name"));hover(c,9);c.takeScreenshot("2852-filled-bread-after-real-disk-reopen");take(c,9);close(c);
            server.accept(p->{var list=p.getInventory().getNonEquipmentItems();int found=-1;for(int i=0;i<list.size();i++)if(list.get(i).has(ModComponents.BREAD)&&list.get(i).is(Items.BREAD)){found=i;break;}check(found>=0&&count(p,Items.BREAD)==2,"Filled bread stays separate from ordinary bread");var s=p.getInventory().getItem(found);var old=p.getMainHandItem();p.getInventory().setItem(found,old);p.setItemInHand(InteractionHand.MAIN_HAND,s);p.removeAllEffects();p.getFoodData().setFoodLevel(0);p.getFoodData().setSaturation(0);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().has(ModComponents.BREAD));c.getInput().lookAt(0,0);c.getInput().holdMouse(3);world.getServer().waitFor(s->!world.getConnection().getServerPlayer().getMainHandItem().is(Items.BREAD));c.getInput().releaseMouse(3);
            server.accept(p->check(p.getFoodData().getFoodLevel()==18&&Math.abs(p.getFoodData().getSaturationLevel()-12.2F)<.01&&p.hasEffect(MobEffects.REGENERATION)&&count(p,ModItems.FIRED_BOWL)==2&&count(p,Items.BREAD)==1,"Actual timed native eating applies18/12.2, weak ginseng and no extra bowl"));c.takeScreenshot("2852-real-bread-eating-nutrition-and-ginseng");
            campfireBread(c, server, stored.get());
        }
        if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        Revision2852Proof.write();PrimitiveSurvival.LOGGER.info("BREAD2852_CLIENT_OK realMilling=true hammerWear2=true realDoughCraft2=true bowlsReturned2=true immediateInventoryBowls=true manualEightAdditions=true plainAndFilledBake=true midHeatDiskReopen=true nativeBreadName=true actualEating18plus12point2=true weakGinseng=true");
    }
}
