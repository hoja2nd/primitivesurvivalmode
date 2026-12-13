package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.DynamicTorchLights;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Actual single-click C2S, Q drops, native light propagation and native save/reopen. */
public final class Revision2833VisualClientTest implements FabricClientGameTest {
    private static final BlockPos TREE=new BlockPos(0,301,0);
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void sync(ServerPlayer p){p.getInventory().setSelectedSlot(0);p.connection.send(new ClientboundSetHeldSlotPacket(0));p.inventoryMenu.broadcastChanges();}
    private static void use(ClientGameTestContext c,InteractionHand hand){c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,hand,new BlockHitResult(Vec3.atCenterOf(TREE),Direction.SOUTH,TREE,false)));c.waitTicks(7);}
    private static void clean(ServerPlayer p){p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();}
    private static ItemStack light(int kind,net.minecraft.server.level.ServerLevel w){
        if(kind==0){var s=new ItemStack(Torches.ITEM);Torches.start(s);return s;}
        if(kind==1||kind==2)return Lanterns.ignite(Lanterns.refill(new ItemStack(kind==1?Lanterns.ITEM:Lanterns.STONE_ITEM),LightingClock.now()),LightingClock.now());
        if(kind==3){var s=new ItemStack(ModItems.EMBER);Embers.resume(s,w);return s;}
        return new ItemStack(Items.GLOWSTONE);
    }
    private static int brightness(ClientGameTestContext c,BlockPos at){return c.computeOnClient(mc->mc.level.getBrightness(LightLayer.BLOCK,at));}
    private static ItemEntity dropped(TestSingleplayerContext w){return w.getServer().computeOnServer(server->server.overworld().getEntitiesOfClass(ItemEntity.class,new AABB(20,300,-6,36,307,6)).stream().findFirst().orElseThrow());}
    private static void prepareDrop(ClientGameTestContext c,TestSingleplayerContext w,int kind){
        w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();clean(p);for(var item:server.overworld().getEntitiesOfClass(ItemEntity.class,new AABB(19,299,-7,37,308,7)))item.discard();p.teleportTo(24.5,301,.5);p.setItemInHand(InteractionHand.MAIN_HAND,light(kind,server.overworld()));sync(p);});c.getInput().lookAt(-90,25);c.waitTicks(8);c.getInput().pressKey(o->o.keyDrop);c.waitTicks(16);
        check(c.computeOnClient(mc->mc.player.getMainHandItem().isEmpty()),"Real Q removes the held emitter");w.getServer().runOnServer(server->w.getConnection().getServerPlayer().teleportTo(22.5,301,.5));c.waitTicks(6);
    }
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;UUID persisted;
        try(var w=c.worldBuilder().adjustSettings(ui->{ui.setName("Resin, dropped light and lamp surfaces2833");ui.setAllowCommands(true);}).create()){
            save=w.getWorldSave();w.getConnection().waitForChunksRender();w.getServer().runOnServer(server->{var level=server.overworld();var p=w.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-4;x<=36;x++)for(int z=-7;z<=7;z++)level.setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);for(int x=20;x<=36;x++)for(int z=-7;z<=7;z++){level.setBlock(new BlockPos(x,307,z),Blocks.STONE.defaultBlockState(),2);for(int y=301;y<307;y++)if(x==20||x==36||x==30||z==-7||z==7)level.setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),2);}server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set 1000");});
            int index=0;
            for(var axe:List.of(Items.IRON_AXE,ModItems.STONE_AXE,ModItems.OBSIDIAN_AXE))for(var hand:InteractionHand.values()){
                int n=index++;w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();clean(p);p.teleportTo(.5,301,3.5);p.setItemInHand(hand,new ItemStack(axe));server.overworld().setBlock(TREE,Pines.LOG.defaultBlockState().setValue(Pines.PineLog.RESIN_LEVEL,3),3);sync(p);});c.getInput().lookAt(180,20);c.waitTicks(8);use(c,hand);
                w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();var state=server.overworld().getBlockState(TREE);check(state.is(Pines.LOG)&&state.getValue(Pines.PineLog.RESIN_LEVEL)==0&&p.getItemInHand(hand).getDamageValue()==0,"A real axe click harvests without debarking or wear: "+axe+" "+hand);p.teleportTo(.5,301,2);});c.waitTicks(22);w.getServer().runOnServer(server->check(w.getConnection().getServerPlayer().getInventory().countItem(ModItems.RESIN)==1,"Exactly one real resin pickup"));c.takeScreenshot("2833-resin-only-single-click-"+n);
                if(n<5){use(c,hand);w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();check(server.overworld().getBlockState(TREE).is(WoodStripping.STRIPPED.get(Pines.LOG))&&p.getItemInHand(hand).getDamageValue()==1&&p.getInventory().countItem(ModItems.RESIN)==1,"The later click strips once without duplicate resin");});}
            }
        }
        try(var w=save.open()){
            w.getConnection().waitForChunksRender();c.waitTicks(10);w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();check(server.overworld().getBlockState(TREE).is(Pines.LOG)&&server.overworld().getBlockState(TREE).getValue(Pines.PineLog.RESIN_LEVEL)==0&&p.getOffhandItem().getDamageValue()==0&&p.getInventory().countItem(ModItems.RESIN)==1,"Actual disk reopen retains bark, harvested resin and zero axe wear");});use(c,InteractionHand.OFF_HAND);w.getServer().runOnServer(server->check(server.overworld().getBlockState(TREE).is(WoodStripping.STRIPPED.get(Pines.LOG))&&w.getConnection().getServerPlayer().getOffhandItem().getDamageValue()==1,"A post-reconnect second click still strips normally"));c.takeScreenshot("2833-resin-save-reopen-second-click");
            for(int kind=0;kind<5;kind++){
                prepareDrop(c,w,kind);var entity=dropped(w);var at=w.getServer().computeOnServer(server->entity.blockPosition().above());c.waitTicks(12);check(brightness(c,at)>0,"A real Q-dropped emitter lights native blocks, kind="+kind);check(brightness(c,new BlockPos(32,302,0))==0,"The dropped light cannot leak through a solid wall");c.takeScreenshot("2833-q-dropped-native-light-"+kind);
                if(kind==4){w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STONE));sync(p);entity.setPickUpDelay(0);p.teleportTo(entity.getX(),301,entity.getZ());});c.waitTicks(15);w.getServer().runOnServer(server->check(w.getConnection().getServerPlayer().getInventory().countItem(Items.GLOWSTONE)==1&&!entity.isAlive(),"Actual pickup removes the dropped glowstone emitter"));}
                else {int itemKind=kind;w.getServer().runOnServer(server->{var expired=entity.getItem().copy();if(itemKind==0)expired.set(ModComponents.TORCH_DEADLINE,LightingClock.now()-Torches.FADE_MILLIS-1);else if(itemKind==3)expired.set(ModComponents.EMBER_DEADLINE,server.overworld().getGameTime()-1);else expired.set(ModComponents.LANTERN_DEADLINE,LightingClock.now()-1);entity.setItem(expired);});c.waitTicks(20);}
                c.waitTicks(15);check(brightness(c,at)==0,"Expiry or pickup removes the old native light without residue, kind="+kind);
            }
            prepareDrop(c,w,2);var lamp=dropped(w);persisted=lamp.getUUID();c.waitTicks(10);c.takeScreenshot("2833-dropped-lamp-before-native-save");
        }
        try(var w=save.open()){
            w.getConnection().waitForChunksRender();c.waitTicks(20);var at=w.getServer().computeOnServer(server->{var lamp=(ItemEntity)server.overworld().getEntity(persisted);check(lamp!=null&&Lanterns.burning(lamp.getItem(),LightingClock.now()),"Dropped lamp fuel and identity survive native save/reopen");return lamp.blockPosition().above();});check(brightness(c,at)>0,"The reopened dropped lamp emits real native block light");c.takeScreenshot("2833-dropped-lamp-native-disk-reopen");
            w.getServer().runOnServer(server->{var level=server.overworld();for(var e:level.getEntitiesOfClass(ItemEntity.class,new AABB(19,299,-7,37,308,7)))e.discard();var p=w.getConnection().getServerPlayer();clean(p);p.teleportTo(.5,301,3.5);for(int x=-2;x<=2;x+=2){var pos=new BlockPos(x,301,0);level.setBlock(pos,Lanterns.STONE_BLOCK.defaultBlockState().setValue(Lanterns.LIT,x==2),3);if(level.getBlockEntity(pos) instanceof Lanterns.LanternEntity lamp&&x>=0){lamp.fuel=LightingRules.lanternLifetime();lamp.deadline=x==2?LightingClock.now()+lamp.fuel:0;lamp.setChanged();}}sync(p);});
            for(int angle:new int[]{150,180,210}){c.getInput().lookAt(angle,40);c.waitTicks(10);c.takeScreenshot("2833-stone-lamp-surface-angle-"+angle);}c.runOnClient(mc->mc.reloadResourcePacks());c.waitFor(mc->mc.gui.overlay()==null);c.waitTicks(10);c.takeScreenshot("2833-stone-lamp-surfaces-after-reload");
        }
        PrimitiveSurvival.LOGGER.info("REVISION2833_VISUAL_OK sixRealAxeHandPackets=true resinOnlyFirstClick=true normalSecondStrip=true diskReopen=true realQDrops=true torchBronzeStoneEmberGlowstone=true actualNativeLight=true occlusion=true expiryAndPickupCleanup=true droppedLampDiskReopen=true lampAnglesAndReload=true");
    }
}
