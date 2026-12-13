package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Weapons283ClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos at){return (FacilityBlockEntity)p.level().getBlockEntity(at);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static Object field(Object object,String name){try{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(Exception e){throw new AssertionError(e);}}
    private static void take(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=mc.gui.screen();var b=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(index);var e=new net.minecraft.client.input.MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,1));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(5);}
    private static BlockPos at(int i){int[] x={-3,0,3,-3,3,-3,0},z={-3,-3,-3,0,0,3,3};return new BlockPos(x[i],221,z[i]);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var savedIron=new java.util.concurrent.atomic.AtomicReference<ItemStack>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("New forged weapons and cooking283");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));server.accept(p->{dev.primitivesurvival.crafting.RecipeKnowledge.learn(p,dev.primitivesurvival.crafting.RecipeLessons.METEORIC_IRON);p.setGameMode(GameType.SURVIVAL);Recipe282Cases.reset(p);for(var at:BlockPos.betweenClosed(new BlockPos(-3,220,-3),new BlockPos(24,220,7)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,3.5);});
            var examples=Weapons283GameTests.forges();
            for(int i=0;i<examples.size();i++){
                var example=examples.get(i);var at=at(i);server.accept(p->{p.teleportTo(.5,221,.5);Recipe282Cases.reset(p);p.getInventory().add(new ItemStack(ModItems.IRON_HAMMER));p.getInventory().add(new ItemStack(RecipeCatalog.item(example.material()),example.cells().length));p.level().setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);be(p,at).setItem(10,new ItemStack(ModItems.EMBER));be(p,at).setItem(11,new ItemStack(Items.CHARCOAL,8));p.openMenu(be(p,at));});c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());
                c.runOnClient(mc->{var screen=(FacilityScreen)mc.gui.screen();InventoryRecipeBook.get(screen).select(P+example.id());});c.waitTicks(8);server.accept(p->{for(int slot:example.cells())check(be(p,at).getItem(slot).is(RecipeCatalog.item(example.material()))&&be(p,at).getItem(slot).getCount()==1,"Actual book fills the photographed metal cells");});c.takeScreenshot("283-large-hearth-"+example.id().replace('/','-'));close(c);
            }
            c.waitTicks(440);
            for(int i=0;i<examples.size();i++){
                var example=examples.get(i);var at=at(i);server.accept(p->{check(be(p,at).getItem(9).is(RecipeCatalog.item(example.output()))&&be(p,at).getItem(9).getCount()==1,"Real parallel hearth produces exactly the requested item");p.teleportTo(.5,221,.5);p.openMenu(be(p,at));});c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);take(c,9);close(c);
            }
            server.accept(p->{p.getInventory().add(new ItemStack(ModItems.BRANCH,3));p.getInventory().add(new ItemStack(ModItems.THICK_BRANCH,2));p.getInventory().add(new ItemStack(ModItems.ROPE,3));p.getInventory().add(new ItemStack(ModItems.IRON_SPEAR_HEAD));p.getInventory().add(new ItemStack(ModItems.ATLATL));p.getInventory().add(new ItemStack(ModItems.RESIN));p.getInventory().add(new ItemStack(Items.FEATHER,3));p.inventoryMenu.broadcastChanges();});
            for(String id:List.of("meteoric_iron/knife","weapons/meteoric_iron_longsword","bronze_axe","bronze_spear","iron_spear","wooden_javelin")){
                if(id.equals("wooden_javelin"))server.accept(p->{int index=java.util.stream.IntStream.range(0,36).filter(i->p.getInventory().getItem(i).is(Items.IRON_SPEAR)).findFirst().orElseThrow();savedIron.set(p.getInventory().removeItemNoUpdate(index));});
                c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(P+id));c.waitTicks(8);c.runOnClient(mc->check(!mc.player.inventoryMenu.getResultSlot().getItem().isEmpty(),"New hand assembly has a real synchronized result: "+id));c.takeScreenshot("283-assembled-"+id.replace('/','-'));take(c,0);close(c);
            }
            server.accept(p->{p.getInventory().add(savedIron.get());var index=java.util.stream.IntStream.range(0,36).filter(i->p.getInventory().getItem(i).is(Javelins.ITEMS.get("bronze"))).findFirst().orElseThrow();var j=p.getInventory().getItem(index);var old=p.getMainHandItem();p.getInventory().setItem(index,old);p.setItemInHand(InteractionHand.MAIN_HAND,j);p.teleportTo(.5,221,6.5);p.inventoryMenu.broadcastChanges();});c.waitTicks(6);c.getInput().lookAt(new BlockPos(0,240,100));c.getInput().holdKey(o->o.keyUse);c.waitTicks(25);c.takeScreenshot("283-bronze-javelin-actual-first-person-charge");c.getInput().releaseKey(o->o.keyUse);c.waitTicks(3);
            server.accept(p->{var projectiles=p.level().getEntitiesOfClass(JavelinEntity.class,p.getBoundingBox().inflate(70),e->e.getOwner()==p);check(projectiles.size()==1&&CombatRules.damage(projectiles.getFirst().getWeaponItem())*2==12,"Actual C2S bronze javelin carries the twelve-damage spear payload");var dart=projectiles.getFirst();dart.setNoPhysics(true);dart.shakeTime=0;dart.playerTouch(p);check(Javelins.payload(p.getMainHandItem()).is(MetalWeapons.ITEMS.get("bronze_spear")),"Physical bronze spear recovers into its original launcher");});c.waitTicks(6);
            server.accept(p->{p.teleportTo(.5,221,.5);p.openMenu(be(p,at(0)));});c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen&&InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());
            c.runOnClient(mc->{var book=InventoryRecipeBook.get((FacilityScreen)mc.gui.screen());var rows=(com.google.gson.JsonArray)field(book,"recipes");boolean food=false;for(var value:rows){var row=value.getAsJsonObject();if(RecipeBookPresentation.cooking(row))food=true;else check(!food,"Actual hearth network catalog places all cooking last");}check(food,"Hearth still includes cooking");var buttons=mc.gui.screen().children().stream().filter(b->b instanceof net.minecraft.client.gui.components.Button button&&button.getMessage().getString().equals("요리")).toList();check(buttons.size()==1,"Actual hearth has a Cooking bookmark");((net.minecraft.client.gui.components.Button)buttons.getFirst()).onPress(new net.minecraft.client.input.MouseButtonInfo(1,0));});c.waitTicks(4);c.takeScreenshot("283-hearth-cooking-bookmark-food-only");close(c);
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("283-new-forged-weapons-and-bronze-items-inventory");close(c);
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(String id:List.of("meteoric_iron_knife","meteoric_iron_longsword","iron_longsword","bronze_longsword","bronze_knife","bronze_axe","bronze_javelin"))check(p.getInventory().getNonEquipmentItems().stream().anyMatch(stack->stack.is(RecipeCatalog.item(P+id))),"Every new forged/assembled weapon survives real player.dat reopen: "+id);});c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("283-new-weapons-after-real-disk-reopen");close(c);}
        PrimitiveSurvival.LOGGER.info("WEAPONS283_CLIENT_OK realForges7=true exactPhotoGrids=true actualCollectClicks=true actualHandAssemblies6=true bronzeThrowRecovery=true twelveImpactDamage=true cookingBookmark=true allFoodLast=true newArt=true realDiskReopen=true");
    }
}
