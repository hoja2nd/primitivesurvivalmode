package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.client.FacilityScreen;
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
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.phys.*;

/** Native container mouse packets, in-game clocks, real placement filters, rendering and disk reopen. */
public final class MeteoricIronClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static Item item(String kind){return MeteoricIron.ITEMS.get("meteoric_iron_"+kind);}
    private static void aim(ClientGameTestContext c,Vec3 point){float[] angle=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());angle[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angle[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(angle[0],angle[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        var hearthPos=new BlockPos(3,301,3);var meteor=new AtomicReference<BlockPos>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Meteoric iron 0.17.0");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitTicks(5);
            for(String metal:List.of("gold","bronze","brass","iron")){
                int defense=metal.equals("gold")?4:metal.equals("iron")?16:10;
                server.accept(p->{String prefix=metal.equals("gold")?"minecraft:golden_":metal.equals("iron")?"minecraft:iron_":"primitive_survival:"+metal+"_";p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(prefix+"helmet"))));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(prefix+"chestplate"))));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.runOnClient(mc->check(mc.player.getArmorValue()==defense,"Real synchronized armor HUD total: "+metal));c.takeScreenshot("armor-hud-"+metal+"-"+(defense/2)+"-icons");
            }
            server.accept(p->{p.level().setBlock(hearthPos,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);var fire=(FacilityBlockEntity)p.level().getBlockEntity(hearthPos);long now=PotBrews.now(p.level());var pot=PotBrews.create("ferment_mead");PotBrews.set(pot,new PotBrew("ferment_mead",0,0,now-2400+15,600,2400));fire.setItem(9,pot);});c.waitTicks(24);
            server.accept(p->{var fire=(FacilityBlockEntity)p.level().getBlockEntity(hearthPos);var pot=fire.getItem(9);check(PotBrews.alcohol(pot)&&PotBrews.content(pot).vinegarTotal()==4800,"Actual native hearth tick finishes alcohol and starts double-length vinegar timer");var b=PotBrews.content(pot);PotBrews.set(pot,b.sour(PotBrews.now(p.level())-2400,2400,4800));p.openMenu(fire);});c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);c.waitTicks(4);
            c.runOnClient(mc->{var menu=(FacilityMenu)mc.player.containerMenu;check(menu.vinegarStage()&&menu.vinegarProgress()>=24&&menu.vinegarProgress()<26,"Native menu packet supplies the half-filled vinegar gauge");});c.takeScreenshot("native-vinegar-gauge-half-complete");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);
            server.accept(p->{var pot=PotBrews.create("beer");PotBrews.set(pot,PotBrews.content(pot).sour(PotBrews.now(p.level())-4800+25,0,4800));p.getInventory().setItem(2,pot);});c.waitTicks(36);
            server.accept(p->{var acid=p.getInventory().getItem(2);check(PotBrews.content(acid).stage().equals("vinegar")&&PotBrews.content(acid).vinegarUses()==3,"Actual inventory ticks complete vinegar with three doses");p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item("helmet")));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(item("chestplate")));p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(item("knife")));p.inventoryMenu.broadcastChanges();});
            c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.getInput().lookAt(0,0);c.waitTicks(6);c.takeScreenshot("weathered-meteoric-equipment-native-worn");
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            server.accept(p->{var acid=p.getInventory().removeItemNoUpdate(2);p.inventoryMenu.getCraftSlots().setItem(0,acid);p.inventoryMenu.getCraftSlots().setItem(8,new ItemStack(Minerals.WHETSTONE));var knife=p.getMainHandItem().copy();knife.setDamageValue(7);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.inventoryMenu.getCraftSlots().setItem(3,knife);HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});
            c.waitFor(mc->MeteoricFinish.etched(mc.player.inventoryMenu.getResultSlot().getItem()));c.takeScreenshot("native-free-placement-etching-preview");
            c.runOnClient(mc->{var screen=(InventoryScreen)mc.gui.screen();var bounds=(ContainerScreenAccessor)screen;var slot=mc.player.inventoryMenu.getResultSlot();var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});
            c.waitFor(mc->MeteoricFinish.etched(mc.player.inventoryMenu.getCarried()));c.takeScreenshot("native-clicked-etched-knife-with-glint");
            server.accept(p->{check(PotBrews.content(p.inventoryMenu.getCraftSlots().getItem(0)).vinegarUses()==2&&p.inventoryMenu.getCraftSlots().getItem(8).getOrDefault(ModComponents.POLISH_WEAR,0)==1,"Native click spends one acid dose and one of4096 stone uses");var knife=p.inventoryMenu.getCarried();check(knife.getDamageValue()==7&&knife.hasFoil(),"Actual packet preserves knife wear and enables native glint");p.inventoryMenu.setCarried(ItemStack.EMPTY);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,knife);p.setItemSlot(EquipmentSlot.HEAD,MeteoricFinish.finish(p.getItemBySlot(EquipmentSlot.HEAD)));p.setItemSlot(EquipmentSlot.CHEST,MeteoricFinish.finish(p.getItemBySlot(EquipmentSlot.CHEST)));p.inventoryMenu.broadcastChanges();});
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.getInput().lookAt(0,0);c.waitTicks(6);c.takeScreenshot("etched-meteoric-equipment-pattern-and-native-glint");c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("etched-meteoric-equipment-native-inventory");c.runOnClient(mc->mc.player.closeContainer());c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            server.accept(p->{var level=p.level();var found=level.findClosestBiome3d(b->b.is(MeteoricIron.HABITATS),new BlockPos(0,80,0),8192,64,64);check(found!=null,"Normal generator contains real eligible meteorite habitats");BlockPos at=null;
                search:for(int x=-32;x<=32;x+=4)for(int z=-32;z<=32;z+=4){int bx=found.getFirst().getX()+x,bz=found.getFirst().getZ()+z;int y=level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,bx,bz);var candidate=new BlockPos(bx,y,bz);if(level.getBiome(candidate).is(MeteoricIron.HABITATS)&&level.getBlockState(candidate.below()).is(MeteoricIron.GROUND)&&MeteoricIron.BLOCK.defaultBlockState().canSurvive(level,candidate)){at=candidate;break search;}}
                check(at!=null,"A suitable dry surface exists in the actual biome");var placed=level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,MeteoricIron.id("meteoric_iron"))).value();var rarity=(RarityFilter)placed.placement().getFirst();long seed=0;RandomSource trial;
                do{trial=RandomSource.create(seed++);}while(!rarity.shouldPlace(null,trial,BlockPos.ZERO)&&seed<1000000);check(seed<1000000,"A deterministic rare draw can exercise the unchanged native filter");seed--;int dx=trial.nextInt(16),dz=trial.nextInt(16);var origin=new BlockPos(at.getX()-dx,0,at.getZ()-dz);
                var before=new HashMap<BlockPos,BlockState>();for(var pos:BlockPos.betweenClosed(at.offset(-18,-8,-18),at.offset(18,8,18)))before.put(pos.immutable(),level.getBlockState(pos));
                check(new net.minecraft.world.level.levelgen.placement.FeaturePlacer(level,level.getChunkSource().getGenerator()).placeWithBiomeCheck(placed,RandomSource.create(seed),origin),"Actual registered rarity/in-square/heightmap/biome pipeline places a meteorite");int changed=0;BlockPos made=null;for(var e:before.entrySet())if(level.getBlockState(e.getKey())!=e.getValue()){changed++;made=e.getKey();check(e.getValue().isAir()&&level.getBlockState(made).is(MeteoricIron.BLOCK),"Generation only replaces one air cell");}
                check(changed==1,"One raw find, with no crater or modified surrounding terrain");meteor.set(made);p.teleportTo(made.getX()+.5,made.getY()+1,made.getZ()-3);dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_METEOR_NATIVE_PLACEMENT biome={} at={} rareSeed={} changedCells={}",level.getBiome(made).unwrapKey(),made,seed,changed);
            });c.waitTicks(35);aim(c,Vec3.atLowerCornerOf(meteor.get()).add(.5,.2,.5));c.takeScreenshot("real-biome-half-buried-raw-meteorite");
            c.runOnClient(mc->check(mc.hitResult instanceof BlockHitResult hit&&hit.getBlockPos().equals(meteor.get()),"Native crosshair hits the exposed half-block meteorite shape"));c.getInput().holdMouse(3);c.waitTicks(2);c.getInput().releaseMouse(3);c.waitTicks(4);
            server.accept(p->{check(p.level().isEmptyBlock(meteor.get()),"Native right click collects the find");int raw=-1;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(MeteoricIron.ITEMS.get("meteoric_iron")))raw=i;check(raw>=0,"Collected meteorite reaches actual inventory");p.getInventory().setItem(5,p.getMainHandItem());p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,p.getInventory().removeItemNoUpdate(raw));p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,Vec3.atLowerCornerOf(meteor.get()).add(.5,0,.5));c.getInput().holdMouse(3);c.waitTicks(2);c.getInput().releaseMouse(3);c.waitTicks(5);
            server.accept(p->{check(p.level().getBlockState(meteor.get()).is(MeteoricIron.BLOCK)&&((MeteoricIron.Deposit)p.level().getBlockEntity(meteor.get())).remaining==1,"Native BlockItem placement consumes the collected raw find and recreates one deposit");p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,p.getInventory().removeItemNoUpdate(5));p.inventoryMenu.broadcastChanges();});c.takeScreenshot("meteorite-after-native-pickup-and-placement");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var state=p.level().getBlockState(meteor.get());check(state.is(MeteoricIron.BLOCK)&&state.getValue(MeteoricIron.BURIAL)==3&&((MeteoricIron.Deposit)p.level().getBlockEntity(meteor.get())).remaining==1,"Real chunk disk reopen preserves burial and remaining harvest count");check(MeteoricFinish.etched(p.getMainHandItem())&&p.getMainHandItem().getDamageValue()==7&&p.getMainHandItem().hasFoil(),"Real player.dat retains etched knife, native glint and original wear");check(p.getInventory().getNonEquipmentItems().stream().anyMatch(stack->PotBrews.pot(stack)&&PotBrews.content(stack).stage().equals("vinegar")&&PotBrews.content(stack).vinegarUses()==2),"Real player.dat keeps two remaining vinegar doses");p.level().getChunkAt(hearthPos);var fire=(FacilityBlockEntity)p.level().getBlockEntity(hearthPos);check(fire!=null&&PotBrews.alcohol(fire.getItem(9))&&PotBrews.content(fire.getItem(9)).vinegarTotal()==4800,"Saved closed-hearth liquor keeps its active vinegar timer");});c.takeScreenshot("meteorite-and-finished-equipment-after-real-disk-reopen");
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_METEOR_CLIENT_OK nativeEtchingClick=true vinegarGauge=true acid3uses=true stone4096uses=true armorHUD=true nativePlacementFilters=true changedAirCells=1 nativePickupAndPlacement=true actualDiskReopen=true");
    }
}
