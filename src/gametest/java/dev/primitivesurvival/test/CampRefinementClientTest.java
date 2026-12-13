package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.*;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Real native crafting, heating, storage click packets, egg uses and world reopen. */
public final class CampRefinementClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void click(ClientGameTestContext c,int index){c.runOnClient(mc->{var s=(AbstractContainerScreen<?>)mc.gui.screen();var b=(ContainerScreenAccessor)s;var slot=s.getMenu().getSlot(index);var e=new MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));s.mouseClicked(e,false);s.mouseReleased(e);});}
    private static void aim(ClientGameTestContext c,Vec3 point){float[] a=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    private static void use(ClientGameTestContext c){c.getInput().holdMouse(3);c.waitTicks(1);c.getInput().releaseMouse(3);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        var pot=new BlockPos(0,301,3);var hearth=new BlockPos(3,301,0);var ids=new UUID[2];TestWorldSave save;
        var chestSounds=new AtomicInteger();net.minecraft.client.sounds.SoundEventListener listener=(sound,event,range)->{if(sound.getIdentifier().toString().contains("block.chest."))chestSounds.incrementAndGet();};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Large pot and camp refinement");ui.setSeed("42");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.getInventory().clearContent();var grid=p.inventoryMenu.getCraftSlots();for(int i:new int[]{0,2,3,5,6,7,8})grid.setItem(i,new ItemStack(Items.CLAY_BALL));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(8);c.takeScreenshot("seven-clay-large-pot-pattern");click(c,0);c.waitFor(mc->mc.player.inventoryMenu.getCarried().is(ModItems.UNFIRED_LARGE_POT));
            server.accept(p->{check(p.inventoryMenu.getCraftSlots().isEmpty(),"Native click consumes exactly seven clay balls");var raw=p.inventoryMenu.getCarried().copy();p.inventoryMenu.setCarried(ItemStack.EMPTY);p.level().setBlock(hearth,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth);be.setItem(4,raw);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.OAK_PLANKS));p.inventoryMenu.broadcastChanges();});c.runOnClient(mc->mc.player.closeContainer());
            aim(c,Vec3.atCenterOf(hearth));use(c);c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);c.waitTicks(215);
            world.getServer().waitFor(s->((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(hearth)).getItem(9).is(Items.DECORATED_POT));c.takeScreenshot("large-pot-fired-in-real-small-hearth");click(c,9);c.waitFor(mc->mc.player.containerMenu.getCarried().is(Items.DECORATED_POT));
            server.accept(p->{p.getInventory().setItem(0,p.containerMenu.getCarried().copy());p.containerMenu.setCarried(ItemStack.EMPTY);p.containerMenu.broadcastChanges();});c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(6);
            aim(c,new Vec3(.5,301,3.5));use(c);c.waitTicks(6);server.accept(p->{check(p.level().getBlockState(pot).is(Blocks.DECORATED_POT),"The actual fired output places the vanilla pot model");p.getInventory().setItem(0,ItemStack.EMPTY);p.getInventory().setItem(9,new ItemStack(Items.WHEAT,37));p.inventoryMenu.broadcastChanges();});c.waitTicks(6);
            c.runOnClient(mc->mc.getSoundManager().addListener(listener));aim(c,Vec3.atCenterOf(pot));use(c);c.waitFor(mc->mc.player.containerMenu instanceof ChestMenu m&&m.getRowCount()==3);
            click(c,27);c.waitFor(mc->mc.player.containerMenu.getCarried().is(Items.WHEAT));click(c,26);c.waitFor(mc->mc.player.containerMenu.getSlot(26).getItem().getCount()==37&&mc.player.containerMenu.getCarried().isEmpty());c.takeScreenshot("native-27-slot-large-pot-real-last-slot-click");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);use(c);c.waitFor(mc->mc.player.containerMenu instanceof ChestMenu);c.runOnClient(mc->check(mc.player.containerMenu.getSlot(26).getItem().getCount()==37,"Reopening preserves the actual server last slot"));c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            c.runOnClient(mc->{mc.getSoundManager().removeListener(listener);check(chestSounds.get()==0,"Opening and closing large pots emits no chest sound");});
            for(int i=0;i<2;i++){final int n=i;String type=i==0?"tribesman":"neanderthal";server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().setItem(0,new ItemStack(Tribes.EGGS.get(type)));p.inventoryMenu.broadcastChanges();});c.waitTicks(6);aim(c,new Vec3(i==0?-2.5:3.5,301,3.5));use(c);c.waitTicks(5);server.accept(p->{var found=p.level().getEntitiesOfClass(TribeNpc.class,new AABB(-9,300,-9,9,307,9),v->v.getType()==Tribes.TYPES.get(type));check(found.size()==1,"A real native egg click creates exactly one "+type);var mob=found.getFirst();mob.setNoAi(true);mob.setPos(n==0?-1:1,301,5);mob.setYRot(180);mob.setYHeadRot(180);mob.yBodyRot=180;ids[n]=mob.getUUID();if(n==1)check(mob.getBbHeight()<p.getBbHeight()&&mob.getBbWidth()>p.getBbWidth(),"Neanderthal is shorter and stockier than the player");});}
            server.accept(p->{p.getInventory().setItem(0,ItemStack.EMPTY);p.teleportTo(.5,301,-1.5);p.inventoryMenu.broadcastChanges();});c.getInput().lookAt(0,0);c.waitTicks(12);
            c.runOnClient(mc->{var mob=(TribeNpc)mc.level.getEntity(ids[1]);var renderer=(TribeRenderer)mc.getEntityRenderDispatcher().getRenderer(mob);var model=renderer.getModel();var head=((ArmPartAccessor)(Object)model.head).primitive$cubes().getFirst();var leg=((ArmPartAccessor)(Object)model.rightLeg).primitive$cubes().getFirst();var body=((ArmPartAccessor)(Object)model.body).primitive$cubes().getFirst();check(Math.abs((model.rightLeg.y+leg.maxY-model.head.y-head.minY)-26)<.001&&body.maxX-body.minX==11,"Actual baked geometry is26px tall with the broad11px chest");});c.takeScreenshot("short-stocky-neanderthal-beside-tribesperson");
            c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.takeScreenshot("native-pot-and-new-eggs-after-resource-reload");save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockEntity(pot) instanceof Container storage&&storage.getContainerSize()==27&&storage.getItem(26).getCount()==37,"Real chunk disk reopen retains27 slots and the final-slot goods");for(var id:ids)check(p.level().getEntity(id) instanceof TribeNpc,"Egg-spawned native NPCs persist without duplication");});aim(c,Vec3.atCenterOf(pot));use(c);c.waitFor(mc->mc.player.containerMenu instanceof ChestMenu);c.takeScreenshot("large-pot-last-slot-after-real-disk-reopen");c.runOnClient(mc->mc.player.closeContainer());}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_CAMP_REFINEMENT_CLIENT_OK sevenClayNativeClick=true realHearthFiring=true nativePotPlacement=true native27SlotClick=true noChestSound=true bothNativeEggs=true shortStockyBakedModel=true reload=true diskReopen=true");
    }
}
