package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import com.google.gson.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;

/** Real book C2S, water placement, Q input, propagated light and native disk reopen. */
public final class Revision2834LightingClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void clean(ServerPlayer p){p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();}
    private static void sync(ServerPlayer p){p.getInventory().setSelectedSlot(0);p.connection.send(new ClientboundSetHeldSlotPacket(0));p.inventoryMenu.broadcastChanges();}
    private static ItemStack light(int k){if(k==0){var s=new ItemStack(Torches.ITEM);Torches.start(s);return s;}return Lanterns.ignite(Lanterns.refill(new ItemStack(k==1?Lanterns.ITEM:Lanterns.STONE_ITEM),LightingClock.now()),LightingClock.now());}
    private static boolean unlit(ItemStack s,int k){return k==0?s.is(ModItems.UNLIT_TORCH)&&s.has(ModComponents.TORCH_FUEL)&&!s.has(ModComponents.TORCH_DEADLINE):Lanterns.is(s)&&!s.has(ModComponents.LANTERN_DEADLINE)&&Lanterns.remaining(s,LightingClock.now())>0;}
    private static void use(ClientGameTestContext c,BlockPos at,Direction side){c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),side,at,false)));c.waitTicks(8);}
    private static JsonArray rows(ClientGameTestContext c){return c.computeOnClient(mc->{try{var field=InventoryRecipeBook.class.getDeclaredField("recipes");field.setAccessible(true);return ((JsonArray)field.get(InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()))).deepCopy();}catch(Exception e){throw new RuntimeException(e);}});}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var ids=new ArrayList<UUID>();
        try(var w=c.worldBuilder().adjustSettings(ui->{ui.setName("Cold ember and water lights2834");ui.setAllowCommands(true);}).create()){
            save=w.getWorldSave();w.getConnection().waitForChunksRender();w.getServer().runOnServer(server->{var level=server.overworld();var p=w.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-2;x<=30;x++)for(int z=-6;z<=6;z++){level.setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);level.setBlock(new BlockPos(x,307,z),Blocks.STONE.defaultBlockState(),2);for(int y=301;y<307;y++)if(x==-2||x==30||z==-6||z==6)level.setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),2);}p.teleportTo(4.5,301,.5);sync(p);});c.waitTicks(20);
            for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
                var at=new BlockPos(station==Facilities.SMALL?4:8,301,-3);w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();clean(p);server.overworld().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);p.teleportTo(at.getX()+.5,301,-.5);p.getInventory().setItem(1,new ItemStack(ModItems.PLANT_FIBER,2));p.getInventory().setItem(2,new ItemStack(ModItems.BOW_DRILL));sync(p);});c.waitTicks(8);use(c,at,Direction.SOUTH);c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);c.waitFor(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).hasCatalog());
                var catalog=rows(c);check(catalog.get(0).getAsJsonObject().get("id").getAsString().equals(RecipeCatalog.HEARTH_EMBER)&&catalog.asList().stream().filter(e->e.getAsJsonObject().get("id").getAsString().equals(RecipeCatalog.HEARTH_EMBER)).count()==1,"Exactly one first ember card in the actual hearth UI");
                c.runOnClient(mc->InventoryRecipeBook.get((FacilityScreen)mc.gui.screen()).select(RecipeCatalog.HEARTH_EMBER));c.waitTicks(10);w.getServer().runOnServer(server->{var be=(FacilityBlockEntity)server.overworld().getBlockEntity(at);var p=w.getConnection().getServerPlayer();check(be.getItem(9).is(ModItems.EMBER)&&be.getItem(9).getCount()==1&&be.burn==0&&p.getInventory().countItem(ModItems.PLANT_FIBER)==1&&ToolWear.damage(p.getInventory().getItem(2))==1,"Real C2S creates ember before ignition at the canonical material/tool cost");});c.takeScreenshot("2834-first-ember-card-cold-hearth-"+station);
                c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,9,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(6);check(w.getServer().computeOnServer(server->w.getConnection().getServerPlayer().getInventory().countItem(ModItems.EMBER)==1),"Actual output extraction obtains one ember");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);
            }
            for(int k=1;k<=2;k++){
                int kind=k;var at=new BlockPos(14+k*3,301,0);w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();clean(p);p.teleportTo(at.getX()+.5,301,2.5);for(var d:Direction.Plane.HORIZONTAL)server.overworld().setBlock(at.relative(d),Blocks.STONE.defaultBlockState(),3);server.overworld().setBlock(at,Blocks.WATER.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,light(kind));sync(p);});c.waitTicks(6);use(c,at.below(),Direction.UP);
                w.getServer().runOnServer(server->{var level=server.overworld();var state=level.getBlockState(at);var be=(Lanterns.LanternEntity)level.getBlockEntity(at);check(state.is(kind==1?Lanterns.BLOCK:Lanterns.STONE_BLOCK)&&state.getValue(BlockStateProperties.WATERLOGGED)&&!state.getValue(Lanterns.LIT)&&be.deadline==0&&be.fuel>0,"Actual underwater item placement extinguishes the lamp and keeps fuel");level.setBlock(at,state.setValue(BlockStateProperties.WATERLOGGED,false),3);});c.waitTicks(8);check(w.getServer().computeOnServer(server->!server.overworld().getBlockState(at).getValue(Lanterns.LIT)),"Drained lamp does not automatically relight");c.takeScreenshot("2834-water-placement-off-"+kind);
            }
            w.getServer().runOnServer(server->{for(int x=12;x<=25;x++)for(int z=-4;z<=4;z++)if(server.overworld().getFluidState(new BlockPos(x,301,z)).isSource()||!server.overworld().getFluidState(new BlockPos(x,301,z)).isEmpty())server.overworld().removeBlock(new BlockPos(x,301,z),false);});c.waitTicks(15);
            for(int k=0;k<3;k++){
                int kind=k;w.getServer().runOnServer(server->{var p=w.getConnection().getServerPlayer();clean(p);p.teleportTo(24.5,301,.5);p.setItemInHand(InteractionHand.MAIN_HAND,light(kind));sync(p);});c.getInput().lookAt(-90,20);c.waitTicks(7);c.getInput().pressKey(o->o.keyDrop);c.waitTicks(15);
                var entity=w.getServer().computeOnServer(server->server.overworld().getEntitiesOfClass(ItemEntity.class,new AABB(23,300,-3,30,306,3),e->kind==0?Torches.is(e.getItem()):e.getItem().is(kind==1?Lanterns.ITEM:Lanterns.STONE_ITEM)).getFirst());var at=w.getServer().computeOnServer(server->{entity.setNeverPickUp();entity.setDeltaMovement(Vec3.ZERO);return entity.blockPosition();});ids.add(entity.getUUID());c.waitTicks(10);
                check(c.computeOnClient(mc->mc.level.getBrightness(LightLayer.BLOCK,at.above()))>0,"Actual dry Q drop emits native block light kind="+kind);c.takeScreenshot("2834-q-dry-light-"+kind);
                w.getServer().runOnServer(server->{for(var d:Direction.Plane.HORIZONTAL)server.overworld().setBlock(at.relative(d),Blocks.STONE.defaultBlockState(),3);server.overworld().setBlock(at,Blocks.WATER.defaultBlockState(),3);w.getConnection().getServerPlayer().teleportTo(22.5,301,3.5);});c.waitTicks(20);
                w.getServer().runOnServer(server->check(unlit(entity.getItem(),kind),"Actual fluid contact permanently extinguishes Q drop kind="+kind));check(c.computeOnClient(mc->mc.level.getBrightness(LightLayer.BLOCK,at.above()))==0,"Client receives the extinguished stack and removes the propagated light kind="+kind);c.takeScreenshot("2834-q-water-off-"+kind);
                w.getServer().runOnServer(server->{entity.teleportTo(24.5,301,4.5);entity.setDeltaMovement(Vec3.ZERO);for(int x=22;x<=29;x++)for(int z=-3;z<=3;z++)if(!server.overworld().getFluidState(new BlockPos(x,301,z)).isEmpty())server.overworld().removeBlock(new BlockPos(x,301,z),false);});c.waitTicks(10);check(w.getServer().computeOnServer(server->unlit(entity.getItem(),kind)),"Drying does not auto-ignite the dropped item");
            }
        }
        try(var w=save.open()){
            w.getConnection().waitForChunksRender();c.waitTicks(20);w.getServer().runOnServer(server->{for(int k=0;k<3;k++){var entity=(ItemEntity)server.overworld().getEntity(ids.get(k));check(entity!=null&&unlit(entity.getItem(),k),"All three extinguished identities and fuel persist on native reopen");}for(int k=1;k<=2;k++){var at=new BlockPos(14+k*3,301,0);check(!server.overworld().getBlockState(at).getValue(Lanterns.LIT)&&((Lanterns.LanternEntity)server.overworld().getBlockEntity(at)).fuel>0,"Placed lamp stays off with fuel after reopen");}});check(c.computeOnClient(mc->mc.level.getBrightness(LightLayer.BLOCK,new BlockPos(24,302,4)))==0,"Reopened extinguished drops have no residual light");c.takeScreenshot("2834-water-extinguished-native-reopen");
        }
        PrimitiveSurvival.LOGGER.info("REVISION2834_LIGHTING_OK bothFirstEmberCards=true actualColdBookCrafts=true canonicalFiberAndDrillWear=true actualWaterPlacementBothLamps=true actualQDropsThreeLights=true actualNativeLightCleanup=true noAutomaticRelight=true fuelPreserved=true nativeDiskReopen=true");
    }
}
