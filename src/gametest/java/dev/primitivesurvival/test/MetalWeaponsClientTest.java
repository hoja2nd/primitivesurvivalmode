package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Actual native mouse crafting/attacks, picking ranges, GUI bars, rendering and player.dat reopen. */
public final class MetalWeaponsClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static Item item(String name){return MetalWeapons.ITEMS.get(name);}
    private static void aim(ClientGameTestContext c,Vec3 point){float[] a=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    private static void outputClick(ClientGameTestContext c){c.runOnClient(mc->{var screen=(InventoryScreen)mc.gui.screen();var b=(ContainerScreenAccessor)screen;var slot=mc.player.inventoryMenu.getResultSlot();var event=new MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var targets=new UUID[2];
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Metal weapons 0.18.0");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.getInventory().clearContent();p.getInventory().setItem(8,new ItemStack(ModItems.IRON_HAMMER));var grid=p.inventoryMenu.getCraftSlots();var metal=dev.primitivesurvival.crafting.RecipeCatalog.item("primitive_survival:bronze_ingot");grid.setItem(1,new ItemStack(metal));grid.setItem(4,new ItemStack(metal));grid.setItem(7,new ItemStack(ModItems.BRANCH));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(7);c.takeScreenshot("native-bronze-longsword-pattern-and-iron-hammer");outputClick(c);c.waitFor(mc->mc.player.inventoryMenu.getCarried().is(item("bronze_longsword")));c.takeScreenshot("native-bronze-longsword-crafting-click");
            server.accept(p->{check(p.getInventory().getItem(8).getDamageValue()==1,"Actual native craft wears iron hammer exactly once");p.getInventory().setItem(20,p.inventoryMenu.getCarried().copy());p.inventoryMenu.setCarried(ItemStack.EMPTY);var dagger=new ItemStack(ModItems.IRON_KNIFE);dagger.setDamageValue(7);dagger.set(DataComponents.CUSTOM_NAME,Component.literal("test dagger"));var grid=p.inventoryMenu.getCraftSlots();grid.clearContent();grid.setItem(0,dagger);grid.setItem(8,new ItemStack(Minerals.WHETSTONE));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.takeScreenshot("scattered-dagger-and-whetstone-preview");outputClick(c);c.waitFor(mc->Sharpening.remaining(mc.player.inventoryMenu.getCarried())==25);c.takeScreenshot("native-sharpened-dagger-blue-bar-and-tooltip");
            server.accept(p->{var dagger=p.inventoryMenu.getCarried().copy();check(dagger.getDamageValue()==7&&CombatRules.damage(dagger)==6&&gridStone(p)==1,"Native C2S sharpen preserves damage, adds exactly1 and spends1/4096 stone");p.inventoryMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.getCraftSlots().clearContent();
                p.getInventory().setItem(0,Sharpening.finish(new ItemStack(item("iron_longsword"))));var half=Sharpening.finish(new ItemStack(item("iron_longsword")));half.hurtAndBreak(13,p.level(),p,ignored->{});p.getInventory().setItem(1,half);var blunt=new ItemStack(item("iron_longsword"));blunt.setDamageValue(40);p.getInventory().setItem(2,blunt);p.getInventory().setItem(3,dagger);p.getInventory().setItem(4,Sharpening.finish(new ItemStack(Items.IRON_AXE)));p.getInventory().setItem(5,Sharpening.finish(new ItemStack(Items.IRON_SPEAR)));p.getInventory().setItem(6,Sharpening.finish(MeteoricFinish.finish(new ItemStack(item("meteoric_iron_longsword")))));p.getInventory().setItem(7,new ItemStack(item("meteoric_iron_longsword")));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.takeScreenshot("actual-inventory-blue-overlay-partial-and-unsharpened-bars");c.runOnClient(mc->mc.player.closeContainer());
            for(String name:List.of("bronze_longsword","iron_longsword","meteoric_iron_longsword","etched")){
                server.accept(p->{p.getInventory().setItem(0,name.equals("etched")?MeteoricFinish.finish(new ItemStack(item("meteoric_iron_longsword"))):new ItemStack(item(name)));p.inventoryMenu.broadcastChanges();});c.waitTicks(16);c.takeScreenshot("first-person-"+name);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.getInput().lookAt(0,0);c.waitTicks(5);c.takeScreenshot("third-person-"+name);c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            }
            server.accept(p->{var mob=EntityTypes.IRON_GOLEM.create(p.level(),EntitySpawnReason.COMMAND);mob.setNoAi(true);mob.setPos(.5,301,4.9);p.level().addFreshEntity(mob);targets[0]=mob.getUUID();p.getInventory().setItem(0,new ItemStack(ModItems.IRON_KNIFE));p.inventoryMenu.broadcastChanges();});c.waitTicks(7);aim(c,new Vec3(.5,302.1,4.9));c.runOnClient(mc->check(!(mc.hitResult instanceof EntityHitResult e&&e.getEntity().getUUID().equals(targets[0])),"Dagger cannot pick a target beyond its3.5 reach"));
            server.accept(p->{p.getInventory().setItem(0,new ItemStack(item("iron_longsword")));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.runOnClient(mc->check(mc.hitResult instanceof EntityHitResult e&&e.getEntity().getUUID().equals(targets[0]),"Longsword native client pick reaches farther"));c.takeScreenshot("longsword-native-range-beyond-dagger");server.accept(p->p.level().getEntity(targets[0]).discard());
            server.accept(p->{for(int i=0;i<2;i++){var mob=EntityTypes.IRON_GOLEM.create(p.level(),EntitySpawnReason.COMMAND);mob.setNoAi(true);mob.setPos(.5+i*.9,301,3.1);p.level().addFreshEntity(mob);targets[i]=mob.getUUID();}var sword=Sharpening.finish(new ItemStack(item("iron_longsword")));sword.hurtAndBreak(Sharpening.remaining(sword)-1,p.level(),p,ignored->{});p.getInventory().setItem(0,sword);p.inventoryMenu.broadcastChanges();});c.waitTicks(20);aim(c,new Vec3(.5,302,3.1));c.getInput().holdMouse(1);c.waitTicks(1);c.getInput().releaseMouse(1);c.waitTicks(5);
            server.accept(p->{var main=(IronGolem)p.level().getEntity(targets[0]);var other=(IronGolem)p.level().getEntity(targets[1]);check(Math.abs(main.getHealth()-94)<.01&&other.getHealth()<100,"Native charged click deals6 to main and performs actual secondary sweep");check(Sharpening.remaining(p.getMainHandItem())==0&&CombatRules.damage(p.getMainHandItem())==5,"The same real attack spends the last edge unit and restores base damage");});c.takeScreenshot("native-sweep-hit-expires-last-blue-durability-unit");
            c.waitTicks(20);server.accept(p->{for(var id:targets){var mob=p.level().getEntity(id);if(mob!=null)mob.discard();}var sword=Sharpening.finish(MeteoricFinish.finish(new ItemStack(item("meteoric_iron_longsword"))));sword.set(DataComponents.CUSTOM_NAME,Component.literal("saved sword"));sword.hurtAndBreak(9,p.level(),p,ignored->{});p.getInventory().setItem(0,sword);var stone=new ItemStack(Minerals.WHETSTONE);stone.set(ModComponents.POLISH_WEAR,23);p.getInventory().setItem(1,stone);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.takeScreenshot("etched-sharpened-longsword-before-save");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var sword=p.getMainHandItem();check(sword.is(item("meteoric_iron_longsword"))&&MeteoricFinish.etched(sword)&&sword.hasFoil()&&sword.getDamageValue()==9&&Sharpening.remaining(sword)==31&&CombatRules.damage(sword)==6&&sword.getHoverName().getString().equals("saved sword"),"Real player.dat reopen preserves weapon, original wear/name, etch, native glint and exact edge life/damage");check(p.getInventory().getItem(1).getOrDefault(ModComponents.POLISH_WEAR,0)==23,"Stone wear persists on disk");});c.takeScreenshot("sharpened-etched-weapon-after-real-disk-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_METAL_WEAPONS_CLIENT_OK nativeCraft=true nativeSharpen=true nativeSweep=true nativeReach=true blueBars=true expiry=true actualDiskReopen=true");
    }
    private static int gridStone(ServerPlayer p){return p.inventoryMenu.getCraftSlots().getItem(8).getOrDefault(ModComponents.POLISH_WEAR,0);}
}
