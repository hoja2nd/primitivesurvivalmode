package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.tribes.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Revision275ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){c.waitTicks(3);float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    private static void slot(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var origin=(ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(index);var e=new MouseButtonEvent(origin.primitive$getLeft()+slot.x+8,origin.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(3);}
    private static int inventory(ClientGameTestContext c,int index){var result=new AtomicInteger();c.runOnClient(mc->result.set(mc.player.inventoryMenu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==index).findFirst().orElseThrow().index));return result.get();}
    private static int grid(ClientGameTestContext c,int index){var result=new AtomicInteger();c.runOnClient(mc->result.set(mc.player.inventoryMenu.getInputGridSlots().get(index).index));return result.get();}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static TribeNpc resident(ServerPlayer p,UUID id,BlockPos home){var n=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);n.configure(id,"woodland",home,false);n.job("resident");n.setNoAi(true);n.setPos(Vec3.atBottomCenterOf(home));p.level().addFreshEntity(n);CampLedger.get(p.level()).register(n);return n;}
    @Override public void runTest(ClientGameTestContext c){
        var horse=new AtomicReference<AbstractHorse>();var last=new AtomicReference<Vec3>();var origin=new AtomicReference<Vec3>();var travelled=new AtomicReference<Double>(0.0);var minimumZ=new AtomicReference<Double>(0.0);var tracking=new AtomicBoolean();var owner=new AtomicReference<ServerPlayer>();var crafting=new AtomicBoolean();var watched=new AtomicInteger();var camps=new ArrayList<UUID>();var playerId=new AtomicReference<UUID>();TestWorldSave save;
        ServerTickEvents.END_SERVER_TICK.register(s->{var p=owner.get();if(p==null||p.level().getServer()!=s)return;
            if(crafting.get()){check(p.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA),"Server preview survives another build without losing its recipe");watched.incrementAndGet();}
            if(tracking.get()){var h=horse.get();var delta=h.position().subtract(last.get());travelled.set(travelled.get()+delta.horizontalDistance());minimumZ.set(Math.min(minimumZ.get(),h.getZ()-origin.get().z));last.set(h.position());}
        });
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Crafting and mounted survival275");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{owner.set(p);playerId.set(p.getUUID());p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();for(int x=-30;x<=30;x++)for(int z=-20;z<=90;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,-5.5);p.getInventory().setItem(0,new ItemStack(ModItems.STONE_PEBBLE,3));p.getInventory().setItem(1,new ItemStack(ModItems.ROPE));p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
            slot(c,inventory(c,0));slot(c,grid(c,0));slot(c,inventory(c,1));slot(c,grid(c,8));c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA));
            c.runOnClient(mc->mc.player.inventoryMenu.getResultSlot().set(ItemStack.EMPTY));c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA));c.takeScreenshot("manual-free-position-bola-preview-repaired");
            String probe=System.getenv("PRIMITIVE_BUILD_PROBE");
            if(probe!=null){
                server.accept(p->crafting.set(true));try{Files.writeString(Path.of(probe+".ready"),"ready");}catch(Exception e){throw new AssertionError(e);}PrimitiveSurvival.LOGGER.info("CRAFT275_CONCURRENT_READY");
                c.waitTicks(1200);check(Files.exists(Path.of(probe)),"A genuinely separate clean/classes build completed while the real crafting screen stayed open");server.accept(p->{crafting.set(false);check(watched.get()>=1000,"Craft result stayed valid throughout concurrent build");});
                c.runOnClient(mc->check(mc.player.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA),"Client preview also survives the separate build"));
            }
            slot(c,0);c.waitFor(mc->mc.player.inventoryMenu.getCarried().is(Mounts.BOLA));server.accept(p->check(p.inventoryMenu.getCraftSlots().isEmpty()&&p.inventoryMenu.getCarried().getCount()==1,"Actual C2S result click consumes exactly one rope and three pebbles after concurrent work"));close(c);
            server.accept(p->{p.getInventory().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);p.getInventory().setItem(0,new ItemStack(ModItems.ROPE));for(int i=0;i<3;i++)p.getInventory().setItem(i+1,new ItemStack(RecipeCatalog.item("primitive_survival:"+List.of("granite","shale","obsidian").get(i)+"_pebble")));p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:bola"));c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Mounts.BOLA));slot(c,0);c.waitFor(mc->mc.player.inventoryMenu.getCarried().is(Mounts.BOLA));c.takeScreenshot("mixed-pebbles-book-autofill-and-native-craft");close(c);
            for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY)){
                server.accept(p->{p.stopRiding();if(horse.get()!=null)horse.get().discard();var h=type.create(p.level(),EntitySpawnReason.COMMAND);h.setNoAi(true);h.setPos(.5,301,.5);h.setYRot(0);p.level().addFreshEntity(h);horse.set(h);p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Mounts.BOLA));p.teleportTo(.5,301,-5);p.inventoryMenu.broadcastChanges();});server.accept(p->check(Mounts.state(horse.get()).capture(new ItemStack(Mounts.BOLA)),"The unchanged successful-bola capture path prepares the mounted-behavior fixture"));c.waitTicks(5);
                server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.teleportTo(.5,301,-1.5);horse.get().setNoAi(false);p.inventoryMenu.broadcastChanges();});aim(c,horse.get().position().add(0,.8,0));c.getInput().pressMouse(3);c.waitFor(mc->mc.player.getVehicle()!=null);
                server.accept(p->{var h=horse.get();check(h.isStanding()&&Mounts.state(h).riding(),"Real mounting begins with native rearing and angry sound");origin.set(h.position());last.set(h.position());travelled.set(0.0);minimumZ.set(0.0);tracking.set(true);});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));c.waitTicks(5);c.takeScreenshot("native-rearing-before-gallop-"+type.toShortString());c.waitTicks(95);
                server.accept(p->{tracking.set(false);var h=horse.get();check(!h.isStanding()&&travelled.get()>12&&h.getZ()-origin.get().z>12&&minimumZ.get()>-1,"The real wild mount gallops predominantly forward without random reversals");PrimitiveSurvival.LOGGER.info("MOUNT275_FORWARD type={} distance={} advance={} minZ={}",type,travelled.get(),h.getZ()-origin.get().z,minimumZ.get());});c.takeScreenshot("continuous-forward-gallop-"+type.toShortString());c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            }
            // A dry headland with a five-block wall and a narrow, safely walkable route around it.
            server.accept(p->{p.stopRiding();horse.get().discard();for(int x=-8;x<=2;x++)for(int y=301;y<=305;y++)p.level().setBlock(new BlockPos(x,y,12),Blocks.STONE.defaultBlockState(),2);for(int x=-12;x<=12;x++)for(int z=0;z<=35;z++)if(Math.abs(x)>8)p.level().setBlock(new BlockPos(x,300,z),Blocks.WATER.defaultBlockState(),2);var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(.5,301,.5);h.setYRot(0);p.level().addFreshEntity(h);horse.set(h);check(Mounts.state(h).capture(),"Cape fixture capture");p.startRiding(h);Mounts.state(h).begin(p);origin.set(h.position());last.set(h.position());travelled.set(0.0);tracking.set(true);});c.waitTicks(180);
            server.accept(p->{tracking.set(false);var h=horse.get();PrimitiveSurvival.LOGGER.info("MOUNT275_CAPE position={} distance={}",h.position(),travelled.get());check(travelled.get()>15&&h.getZ()>14&&h.getY()>300&&!h.isInWater(),"The mount actually passes around a tall obstacle on a dry cape without remaining stuck or running into water");});c.takeScreenshot("cape-gallop-around-tall-wall");
            var cow=new AtomicReference<net.minecraft.world.entity.animal.cow.Cow>();
            server.accept(p->{p.stopRiding();horse.get().discard();p.teleportTo(.5,301,45);var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(.5,301,48);h.tameWithName(p);Mounts.state(h).reins.setItem(0,new ItemStack(ModItems.ROPE));h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.28);p.level().addFreshEntity(h);horse.set(h);var a=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);a.setNoAi(true);a.setPos(.5,301,55);p.level().addFreshEntity(a);cow.set(a);p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();});aim(c,horse.get().position().add(0,.8,0));c.getInput().pressMouse(3);c.waitFor(mc->mc.player.getVehicle()!=null);c.getInput().lookAt(0,0);c.getInput().holdKey(o->o.keyUp);c.waitTicks(28);c.getInput().releaseKey(o->o.keyUp);server.accept(p->check(cow.get().getHealth()<cow.get().getMaxHealth(),"Actual native ridden forward input causes collision damage without an attack click"));c.takeScreenshot("native-mounted-contact-damages-cow");
            // Actual player actions against three distinct camps; role propagation also has server tests.
            var target=new AtomicReference<TribeNpc>();var stock=new AtomicReference<AbstractHorse>();var animal=new AtomicReference<net.minecraft.world.entity.animal.cow.Cow>();var fixture=new BlockPos(-20,301,-5);
            for(int action=0;action<3;action++){
                int kind=action;var id=UUID.randomUUID();camps.add(id);server.accept(p->{p.stopRiding();horse.get().discard();p.setGameMode(GameType.SURVIVAL);p.teleportTo(-20.5,301,-7.5);var ledger=CampLedger.get(p.level());ledger.ensure(id,p.level(),fixture,"woodland");ledger.sites(id,new CampSites(6,15,5,Map.of("fixtures",List.of(fixture)),Map.of(),CampSites.Raid.EMPTY));target.set(resident(p,id,new BlockPos(-24,301,-5)));p.setItemInHand(InteractionHand.MAIN_HAND,kind==1?ItemStack.EMPTY:new ItemStack(Items.IRON_AXE));if(kind==0)p.level().setBlock(fixture,Blocks.CRAFTING_TABLE.defaultBlockState(),2);if(kind==1){var a=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);a.setNoAi(true);a.setTamed(true);a.setPos(-20.5,301,-5.5);CampLivestock.assign(a,id,fixture);p.level().addFreshEntity(a);stock.set(a);}if(kind==2){var a=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);a.setNoAi(true);a.setHealth(1);a.setPos(-20.5,301,-5.5);CampLivestock.assign(a,id,fixture);p.level().addFreshEntity(a);animal.set(a);}p.inventoryMenu.broadcastChanges();});c.waitTicks(8);
                if(kind==0){aim(c,Vec3.atCenterOf(fixture));c.getInput().holdMouse(1);world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getBlockState(fixture).isAir());c.getInput().releaseMouse(1);}else{aim(c,(kind==1?stock.get():animal.get()).position().add(0,.8,0));c.getInput().pressMouse(kind==1?3:1);}
                world.getServer().waitFor(s->CampLedger.get(world.getConnection().getServerPlayer().level()).hostile(id,playerId.get()));server.accept(p->{check(target.get().getTarget()==p&&!target.get().tradeAllowed(p),"Real destruction/mount/kill switches the camp resident into hostility and closes trade");p.stopRiding();if(stock.get()!=null)stock.get().discard();});c.takeScreenshot("actual-camp-hostility-action-"+kind);
            }
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        }finally{owner.set(null);tracking.set(false);crafting.set(false);}
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var id:camps)check(CampLedger.get(p.level()).hostile(id,playerId.get()),"All three real camp offenses stay hostile after a genuine disk reopen");});}
        if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris shader actually active");}catch(Exception e){throw new AssertionError(e);}});
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_REVISION275_OK manualC2S=true stalePreviewRepair=true concurrentBuildTicks={} mixedBookC2S=true rearingNative2=true forwardGallop2=true capeWallDetour=true actualRiddenImpact=true camp3C2S=true reload=true diskReopen=true iris={}",watched.get(),FabricLoader.getInstance().isModLoaded("iris"));
    }
}
