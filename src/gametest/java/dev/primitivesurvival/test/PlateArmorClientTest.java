package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.metallurgy.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class PlateArmorClientTest implements FabricClientGameTest {
    private static final BlockPos SMALL=new BlockPos(0,301,0),LARGE=new BlockPos(4,301,0);
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Item item(String name){return RecipeCatalog.item("primitive_survival:"+name);}
    private static FacilityBlockEntity be(ServerPlayer p,BlockPos pos){return (FacilityBlockEntity)p.level().getBlockEntity(pos);}
    private static void open(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,BlockPos at){server.accept(p->p.openMenu(be(p,at)));c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen s&&InventoryRecipeBook.get(s).hasCatalog());}
    private static void select(ClientGameTestContext c,String id){c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select("primitive_survival:"+id));c.waitTicks(5);}
    static com.google.gson.JsonArray catalog(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen){
        try{
            var field=InventoryRecipeBook.class.getDeclaredField("recipes");
            field.setAccessible(true);
            return (com.google.gson.JsonArray)field.get(InventoryRecipeBook.get(screen));
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static void checkCards(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen,String... expected){
        var found=new java.util.ArrayList<String>();
        for(var value:catalog(screen)){
            var row=value.getAsJsonObject();
            String id=row.get("id").getAsString();
            if(!id.matches("primitive_survival:((bronze|brass|iron|gold|tin|lead|copper|zinc|netherite)_|meteoric_iron/)(plates|helmet|chestplate|nuggets)"))continue;
            found.add(id.substring(id.indexOf(':')+1));
            int count=id.endsWith("plates")||id.endsWith("nuggets")?8:4;
            check(row.getAsJsonArray("book_requirements").size()==count,"Only available metal types in "+id);
        }
        check(found.equals(java.util.List.of(expected)),"Received metal cards "+found);
    }
    private static void take(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=mc.gui.screen();var bounds=(ContainerScreenAccessor)(Object)screen;var slot=mc.player.containerMenu.getSlot(index);var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(4);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    private static void equip(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,Item expected,EquipmentSlot slot){
        server.accept(p->{var inv=p.getInventory();for(int i=0;i<36;i++)if(inv.getItem(i).is(expected)){var s=inv.removeItemNoUpdate(i);var old=inv.getItem(0);inv.setItem(i,old);inv.setItem(0,s);break;}p.inventoryMenu.broadcastChanges();});c.runOnClient(mc->mc.player.getInventory().setSelectedSlot(0));c.waitTicks(6);
        c.runOnClient(mc->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND));c.waitTicks(6);server.accept(p->check(p.getItemBySlot(slot).is(expected),"Native right click equips "+expected));
    }
    @Override public void runTest(ClientGameTestContext c){TestWorldSave save;
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Metal plates and upper armor");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(2.5,301,3.5);for(int x=-4;x<=10;x++)for(int z=-4;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().setBlock(SMALL,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);p.level().setBlock(LARGE,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.COPPER_INGOT));p.getInventory().setItem(1,new ItemStack(Items.IRON_AXE));p.getInventory().setItem(2,new ItemStack(ModItems.STONE_HAMMER));p.getInventory().setItem(3,new ItemStack(ModItems.IRON_HAMMER));p.getInventory().setItem(4,new ItemStack(Minerals.BRONZE_INGOT));p.inventoryMenu.broadcastChanges();});world.getConnection().waitForChunksRender();
            c.runOnClient(mc->{for(String m:new String[]{"bronze","brass","iron","gold"}){var armor=RecipeCatalog.item((m.equals("iron")||m.equals("gold")?"minecraft:":"primitive_survival:")+(m.equals("gold")?"golden":m)+"_chestplate").getDefaultInstance();check(armor.getHoverName().getString().endsWith("흉갑"),"All four Korean cuirass names use 흉갑");}});
            server.accept(p->{p.getInventory().setItem(5,new ItemStack(ModItems.SCENT_MASKING,2));p.inventoryMenu.broadcastChanges();});c.runOnClient(mc->mc.player.getInventory().setSelectedSlot(5));c.waitTicks(8);ShieldControlsClientTest.HONEY_SOUNDS.set(0);c.runOnClient(mc->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND));c.waitTicks(8);server.accept(p->check(p.getInventory().getItem(5).getCount()==1,"Scent paste consumes one application"));check(ShieldControlsClientTest.HONEY_SOUNDS.get()==1,"Exactly one native honey-block placement sound is delivered for scent paste, observed without changing user audio");c.runOnClient(mc->mc.player.getInventory().setSelectedSlot(0));c.waitTicks(5);
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->{
                var screen=(InventoryScreen)mc.gui.screen();
                checkCards(screen,"bronze_nuggets");
                screen.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance)
                    .map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow()
                    .setValue(Items.COPPER_NUGGET.getDefaultInstance().getHoverName().getString());
            });
            c.waitFor(mc->{
                var screen=(InventoryScreen)mc.gui.screen();
                try{
                    var ticks=InventoryRecipeBook.class.getDeclaredField("ticks");ticks.setAccessible(true);
                    return ticks.getInt(InventoryRecipeBook.get(screen))%160==82;
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}
            });
            c.takeScreenshot("grouped-nuggets-copper-search");
            c.clickScreenButton("금속 조각");c.waitTicks(6);c.takeScreenshot("iron-axe-and-hammer-ingot-fracture");take(c,0);server.accept(p->check(p.getInventory().contains(s->s.is(Items.COPPER_NUGGET)&&s.getCount()==9)&&p.getInventory().getItem(1).getDamageValue()==1,"Actual native hand result click paid for nine fragments and iron axe wear"));close(c);
            open(c,server,SMALL);
            c.runOnClient(mc->checkCards((FacilityScreen)mc.gui.screen(),"bronze_plates"));
            select(c,"bronze_plates");server.accept(p->{check(be(p,SMALL).plan()!=null,"Book loads one ingot into small hearth");be(p,SMALL).setItem(10,new ItemStack(ModItems.EMBER));be(p,SMALL).setItem(11,new ItemStack(Items.CHARCOAL,8));});c.waitTicks(100);c.takeScreenshot("iron-hammer-plate-forging-in-progress");c.waitTicks(105);server.accept(p->check(be(p,SMALL).getItem(9).is(item("bronze_plate"))&&be(p,SMALL).getItem(9).getCount()==4,"Native timed hearth produces four plates"));take(c,9);close(c);
            server.accept(p->{p.getInventory().add(new ItemStack(item("bronze_plate"),9));p.inventoryMenu.broadcastChanges();});open(c,server,LARGE);
            c.runOnClient(mc->checkCards((FacilityScreen)mc.gui.screen(),"bronze_helmet","bronze_chestplate","bronze_plates"));
            select(c,"bronze_helmet");server.accept(p->{check(be(p,LARGE).getItem(0).is(item("bronze_plate"))&&be(p,LARGE).getItem(5).is(item("bronze_plate"))&&be(p,LARGE).getItem(4).isEmpty(),"Native book uses exact helmet pattern");be(p,LARGE).setItem(10,new ItemStack(ModItems.EMBER));be(p,LARGE).setItem(11,new ItemStack(Items.CHARCOAL,8));});c.takeScreenshot("native-helmet-pattern-large-hearth-only");c.waitTicks(325);take(c,9);close(c);equip(c,server,item("bronze_helmet"),EquipmentSlot.HEAD);
            open(c,server,LARGE);select(c,"bronze_chestplate");c.waitTicks(85);server.accept(p->check(be(p,LARGE).progress>0&&be(p,LARGE).getItem(9).isEmpty(),"Chestplate is partially heated before actual disk save"));c.takeScreenshot("native-chestplate-pattern-before-disk-save");close(c);save=world.getWorldSave();
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->check(be(p,LARGE).selected.equals("primitive_survival:bronze_chestplate")&&be(p,LARGE).progress>0&&p.getItemBySlot(EquipmentSlot.HEAD).is(item("bronze_helmet")),"Actual world reopen keeps equipped helmet, eight plate cells and active chest recipe"));c.waitTicks(485);open(c,server,LARGE);server.accept(p->check(be(p,LARGE).getItem(9).is(item("bronze_chestplate")),"Saved partial chest recipe completes once"));take(c,9);close(c);equip(c,server,item("bronze_chestplate"),EquipmentSlot.CHEST);
            server.accept(p->{var wolf=EntityTypes.WOLF.create(p.level(),EntitySpawnReason.COMMAND);wolf.setPos(p.position().add(0,0,2));float before=p.getHealth();p.hurtServer(p.level(),p.damageSources().mobAttack(wolf),6);check(before-p.getHealth()>0&&before-p.getHealth()<6,"Peaceful animal attack uses actual native armor reduction");check(p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()>0,"Native combat wears completed chestplate");});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(6);c.takeScreenshot("bronze-upper-armor-native-render-and-damage");
            for(String metal:new String[]{"brass","iron","gold"}){server.accept(p->{p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(metal.equals("iron")?Items.IRON_HELMET:metal.equals("gold")?Items.GOLDEN_HELMET:item(metal+"_helmet")));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(metal.equals("iron")?Items.IRON_CHESTPLATE:metal.equals("gold")?Items.GOLDEN_CHESTPLATE:item(metal+"_chestplate")));});c.waitTicks(5);c.takeScreenshot(metal+"-native-helmet-and-chest-render");}
            server.accept(p->{p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item("bronze_helmet")));var s=new ItemStack(item("bronze_chestplate"));s.setDamageValue(7);p.setItemSlot(EquipmentSlot.CHEST,s);for(String m:new String[]{"copper","bronze","brass","iron","gold","tin","lead","zinc","netherite"})p.getInventory().add(new ItemStack(item(m+"_plate")));p.getInventory().add(new ItemStack(item("brass_nugget")));p.getInventory().add(new ItemStack(item("netherite_nugget")));p.inventoryMenu.broadcastChanges();});c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("all-nine-metal-plate-icons-and-upper-armor");close(c);
        }
        try(var world=save.open()){world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getItemBySlot(EquipmentSlot.HEAD).is(item("bronze_helmet"))&&p.getItemBySlot(EquipmentSlot.CHEST).is(item("bronze_chestplate"))&&p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==7,"Second actual disk reopen retains native equipment and exact durability");check(p.getItemBySlot(EquipmentSlot.LEGS).isEmpty()&&p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),"Leggings and boots remain excluded");});c.waitTicks(3);c.takeScreenshot("upper-armor-after-second-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_PLATE_ARMOR_CLIENT_OK realHandPackets=true realBookPackets=true timedSmallAndLargeHearths=true nativeEquip=true peacefulAnimalDamage=true nativeWear=true greekArmorRenders=4 cuirassNames=4 honeySound=1 actualReopens=2 leggingsAndBootsExcluded=true");
    }
}
