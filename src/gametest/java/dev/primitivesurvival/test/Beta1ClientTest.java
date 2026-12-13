package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.appearance.AppearanceTextures;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Real native input/packets, mounted physics, GUI purchases and a genuine world close/reopen. */
public final class Beta1ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);}
    private static void slot(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var at=screen.getMenu().getSlot(index);var b=(ContainerScreenAccessor)screen;var e=new MouseButtonEvent(b.primitive$getLeft()+at.x+8,b.primitive$getTop()+at.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(4);}
    private static int inventorySlot(ClientGameTestContext c,int inventoryIndex){var out=new AtomicInteger();c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();out.set(screen.getMenu().slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==inventoryIndex).findFirst().orElseThrow().index);});return out.get();}
    private static void firstOffer(ClientGameTestContext c){c.runOnClient(mc->{var screen=(TribeTradeScreen)mc.gui.screen();var b=screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).findFirst().orElseThrow();var e=new MouseButtonEvent(b.getX()+10,b.getY()+10,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(5);}
    private static void rightSlot(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var at=screen.getMenu().getSlot(index);var b=(ContainerScreenAccessor)screen;var e=new MouseButtonEvent(b.primitive$getLeft()+at.x+8,b.primitive$getTop()+at.y+8,new MouseButtonInfo(3,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(4);}
    private static void proposal(ClientGameTestContext c,int source){if(source==0){slot(c,TradeMenu.inventorySlot(0));for(int i=0;i<5;i++)rightSlot(c,TradeMenu.GIVE_START);slot(c,TradeMenu.inventorySlot(0));}else rightSlot(c,TradeMenu.inventorySlot(source));rightSlot(c,TradeMenu.NPC_START);c.waitFor(mc->((TradeMenu)mc.player.containerMenu).status()==1);c.takeScreenshot("bilateral-proposal-no-item-prices");}
    private static int coins(ServerPlayer p,Item type){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(type)).mapToInt(ItemStack::getCount).sum();}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var horseId=new AtomicReference<UUID>();var horseEntity=new AtomicReference<AbstractHorse>();var riderTicks=new AtomicInteger();var campIds=new ArrayList<UUID>();var npcIds=new ArrayList<UUID>();var savedAppearance=new ArrayList<dev.primitivesurvival.appearance.AppearanceProfile>();var home=new BlockPos(12,301,5);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Beta1 mounts camps and trade");ui.setSeed("42");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();for(int x=-32;x<=40;x++)for(int z=-32;z<=32;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);p.teleportTo(.5,301,-6.5);p.getInventory().setItem(0,new ItemStack(Torches.ITEM));p.inventoryMenu.broadcastChanges();});
            c.waitTicks(15);aim(c,new Vec3(.5,302,0));c.takeScreenshot("native-candle-flame-enlarged-firstperson");c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(4);c.takeScreenshot("native-candle-flame-enlarged-thirdperson");c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            for(Item item:List.of(Torches.ITEM,Lanterns.ITEM,ModItems.EMBER,ModItems.BRANCH)){
                server.accept(p->{p.getInventory().setItem(0,new ItemStack(item));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(item));c.getInput().pressKey(o->o.keyDrop);c.waitTicks(4);c.runOnClient(mc->check(mc.player.getMainHandItem().isEmpty(),"One actual Q clears "+item));server.accept(p->check(p.getMainHandItem().isEmpty(),"Server agrees after one Q"));
            }
            c.takeScreenshot("one-drop-clears-torch-and-other-timed-items");
            server.accept(p->{var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setNoAi(true);h.setPos(.5,301,.5);p.level().addFreshEntity(h);horseEntity.set(h);horseId.set(h.getUUID());p.getInventory().setItem(0,new ItemStack(Mounts.BOLA,2));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);aim(c,new Vec3(.5,301.5,.5));c.getInput().pressMouse(3);
            world.getServer().waitFor(s->Mounts.state(horseEntity.get()).captured());c.waitTicks(3);c.runOnClient(mc->check(((MountAccess)mc.level.getEntity(horseEntity.get().getId())).primitive$mountPhase()==1,"Capture state is synchronized"));c.takeScreenshot("physical-bola-captures-native-horse");
            server.accept(p->{p.getInventory().setItem(0,ItemStack.EMPTY);p.teleportTo(.5,301,-1.5);horseEntity.get().setNoAi(false);p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,new Vec3(.5,302,.5));c.getInput().pressMouse(3);c.waitFor(mc->mc.player.getVehicle()!=null);
            server.accept(p->{var state=Mounts.state(horseEntity.get());check(state.riding()&&!state.captured()&&!horseEntity.get().isTamed()&&horseEntity.get().getControllingPassenger()==null,"Native mount starts uncontrolled bucking");riderTicks.set(state.required());});
            c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));c.waitTicks(12);c.takeScreenshot("uncontrolled-bucking-native-horse-and-rider");
            c.waitTicks(riderTicks.get()+5);server.accept(p->{check(horseEntity.get().isTamed()&&horseEntity.get().getOwnerReference().getUUID().equals(p.getUUID())&&p.getVehicle()==horseEntity.get(),"Real continuously ridden server ticks tame without ejecting player");horseEntity.get().setNoAi(true);p.getInventory().setItem(0,new ItemStack(ModItems.ROPE,3));p.inventoryMenu.broadcastChanges();horseEntity.get().openCustomInventoryScreen(p);});
            c.waitFor(mc->mc.gui.screen() instanceof HorseInventoryScreen);c.takeScreenshot("native-horse-inventory-dedicated-reins-and-saddle-bags");var reinsIndex=new AtomicInteger();c.runOnClient(mc->reinsIndex.set(mc.player.containerMenu.slots.size()-1));int ropeSlot=inventorySlot(c,0);slot(c,ropeSlot);slot(c,reinsIndex.get());slot(c,ropeSlot);
            server.accept(p->check(Mounts.state(horseEntity.get()).reins.getItem(0).is(ModItems.ROPE)&&p.getInventory().getItem(0).getCount()==2,"Native click installs exactly one reusable rope"));close(c);
            var start=new AtomicReference<Vec3>();server.accept(p->{horseEntity.get().teleportTo(.5,301,.5);horseEntity.get().setDeltaMovement(Vec3.ZERO);horseEntity.get().resetFallDistance();});c.runOnClient(mc->{mc.player.getVehicle().snapTo(.5,301,.5,0,0);mc.player.getVehicle().setDeltaMovement(Vec3.ZERO);});c.getInput().lookAt(0,0);c.waitTicks(4);
            server.accept(p->{start.set(horseEntity.get().position());horseEntity.get().setNoAi(false);check(horseEntity.get().getControllingPassenger()==p&&!horseEntity.get().isSaddled(),"Reins supply native rider control without saddle");});c.getInput().holdKey(o->o.keyUp);c.waitTicks(8);c.getInput().releaseKey(o->o.keyUp);server.accept(p->check(horseEntity.get().position().distanceToSqr(start.get())>.25,"Actual rider input moves the reins-equipped horse"));c.takeScreenshot("reins-only-native-riding");
            server.accept(p->{horseEntity.get().setNoAi(true);p.getInventory().setItem(0,new ItemStack(Items.SADDLE));p.getInventory().setItem(1,new ItemStack(Items.DIAMOND,3));p.inventoryMenu.broadcastChanges();horseEntity.get().openCustomInventoryScreen(p);});c.waitFor(mc->mc.gui.screen() instanceof HorseInventoryScreen);slot(c,inventorySlot(c,0));slot(c,0);slot(c,inventorySlot(c,1));slot(c,10);
            server.accept(p->check(horseEntity.get().isSaddled()&&((MountAccess)horseEntity.get()).primitive$cargo().getItem(8).getCount()==3,"Real native saddle and last cargo slot clicks commit"));c.takeScreenshot("saddle-equipped-leather-storage-bags");close(c);c.waitTicks(3);c.takeScreenshot("leather-saddle-pouches-native-thirdperson");
            server.accept(p->{p.stopRiding();p.teleportTo(12.5,301,2);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,6));p.getInventory().setItem(1,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,5));
                for(int i=0;i<4;i++){String culture=TribeData.CULTURES.get(i);var at=home.offset(i*5,0,0);p.level().setBlock(at,CampStandard.BLOCK.defaultBlockState().setValue(CampStandard.CULTURE,i),3);var n=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);var id=UUID.randomUUID();n.configure(id,culture,at,false);((CampStandard.Marker)p.level().getBlockEntity(at)).configure(id,culture);n.setNoAi(true);n.setPos(Vec3.atBottomCenterOf(at.offset(0,0,-1)));p.level().addFreshEntity(n);n.tradeAllowed(p);n.stock().clearContent();n.stock().setItem(0,new ItemStack(ModItems.ROPE,8));campIds.add(id);npcIds.add(n.getUUID());savedAppearance.add(n.appearance());}
                p.inventoryMenu.broadcastChanges();});
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(6);aim(c,new Vec3(19,302,5));c.takeScreenshot("four-cultures-reuse-existing-random-presets");
            server.accept(p->p.teleportTo(12.5,301,2));c.waitTicks(4);aim(c,new Vec3(12.5,302,4.5));c.getInput().pressMouse(3);c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen&&!screen.getMenu().npcStock().isEmpty());c.takeScreenshot("server-synchronized-native-trade-ui");proposal(c,0);firstOffer(c);server.accept(p->check(coins(p,Minerals.GOLD_COIN)==1&&coins(p,ModItems.ROPE)==8,"Real button packet exchanges only offered gold against finite stock"));c.takeScreenshot("successful-gold-coin-purchase");close(c);
            server.accept(p->{((TribeNpc)p.level().getEntity(npcIds.getFirst())).stock().setItem(0,new ItemStack(ModItems.ROPE,8));for(int seed=0;;seed++)if(net.minecraft.util.RandomSource.create(seed).nextDouble()<TribeData.get().detection()){p.getRandom().setSeed(seed);break;}TribeTrade.open(p,(TribeNpc)p.level().getEntity(npcIds.getFirst()));});c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen screen&&!screen.getMenu().npcStock().isEmpty());proposal(c,1);firstOffer(c);c.waitFor(mc->mc.gui.screen()==null);
            server.accept(p->{check(CampLedger.get(p.level()).hostile(campIds.getFirst(),p.getUUID())&&coins(p,Minerals.COUNTERFEIT_GOLD_COIN)==5&&coins(p,ModItems.ROPE)==8,"Actual caught trade cancels payment and output");check(!CampLedger.get(p.level()).hostile(campIds.get(1),p.getUUID()),"Other camp remains neutral");var n=(TribeNpc)p.level().getEntity(npcIds.getFirst());n.setNoAi(false);n.setPos(p.position().add(1,0,0));p.setInvulnerableTime(0);p.setHealth(20);});c.waitTicks(25);server.accept(p->{check(p.getHealth()<20,"Hostile camp NPC inflicts real player damage");for(var id:npcIds)((TribeNpc)p.level().getEntity(id)).setNoAi(true);p.setHealth(20);});c.takeScreenshot("caught-counterfeit-hostility-real-damage");
            server.accept(p->{var n=Tribes.TYPES.get("neanderthal").create(p.level(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"neanderthal",new BlockPos(5,301,8),false);n.setPos(5.5,301,7.5);n.setYRot(180);n.setYHeadRot(180);n.yBodyRot=180;n.setNoAi(true);p.level().addFreshEntity(n);p.teleportTo(5.5,301,3);});c.waitTicks(4);aim(c,new Vec3(5.5,302,7.5));c.takeScreenshot("dedicated-stout-neanderthal-model-and-stone-equipment");
            c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.takeScreenshot("tribal-models-and-held-flame-after-resource-reload");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var h=(AbstractHorse)p.level().getEntity(horseId.get());check(h!=null&&h.isTamed()&&h.isSaddled()&&Mounts.state(h).reins.getItem(0).is(ModItems.ROPE)&&((MountAccess)h).primitive$cargo().getItem(8).getCount()==3,"Native horse owner, saddle, reins and cargo survive actual disk reopen");
                check(CampLedger.get(p.level()).hostile(campIds.getFirst(),p.getUUID())&&!CampLedger.get(p.level()).hostile(campIds.get(1),p.getUUID()),"Independent politics survive actual server save/restart");for(int i=0;i<npcIds.size();i++){var n=(TribeNpc)p.level().getEntity(npcIds.get(i));check(n!=null&&n.appearance().equals(savedAppearance.get(i))&&n.campId().equals(campIds.get(i)),"Each NPC keeps exact preset and affiliation");}});c.takeScreenshot("beta1-native-world-after-disk-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_BETA1_CLIENT_OK actualQ4=true realBola=true continuousRiddenTicks={} nativeReins=true realRidingInput=true saddleCargo=true cultures4=true realTradePackets=true fakeCancellation=true campHostility=true realDamage=true resourceReload=true diskReopen=true",riderTicks.get());
    }
}
