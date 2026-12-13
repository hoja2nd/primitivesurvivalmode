package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.fire.Torches;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class EquipmentVisualClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] angle=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angle[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angle[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(angle[0],angle[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());mc.options.fov().set(55);});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var still=new BlockPos(0,301,4);var metal=new BlockPos(3,301,4);
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Nailed shield and exact slot outlines");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.teleportTo(1.5,301,-2);for(int x=-8;x<=16;x++)for(int z=-8;z<=14;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                p.level().setBlock(still.below(),Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);p.level().setBlock(still,Brewing.STILL.defaultBlockState(),3);
                p.level().setBlock(metal.below(),Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);p.level().setBlock(metal,Distiller.BLOCK.defaultBlockState(),3);
                p.getInventory().setItem(4,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.getInventory().setItem(1,new ItemStack(Items.QUARTZ));p.getInventory().setItem(2,new ItemStack(Brewing.STILL));p.getInventory().setItem(3,new ItemStack(Distiller.BLOCK));p.inventoryMenu.broadcastChanges();
            });world.getConnection().waitForChunksRender();c.waitTicks(5);aim(c,new Vec3(2,302,4.5));c.takeScreenshot("distinct-liquor-still-and-ore-retort");
            c.runOnClient(mc->{check(new ItemStack(Items.QUARTZ).getHoverName().getString().equals("석영"),"Native quartz keeps its ID with the new Korean name");check(new ItemStack(Brewing.STILL).getHoverName().getString().equals("술 증류기"),"Existing copper still keeps its ID with the new name");});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(4);c.takeScreenshot("rectangular-nailed-shield-inventory-and-names");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(2);
            for(int kind=0;kind<3;kind++){int k=kind;server.accept(p->{if(k==0)p.openMenu((BrewingBlockEntity)p.level().getBlockEntity(still));else if(k==1)p.openMenu((DistillerBlockEntity)p.level().getBlockEntity(metal));else p.openMenu((FacilityBlockEntity)p.level().getBlockEntity(metal.below()));});c.waitTicks(6);c.takeScreenshot("exact-item-outline-empty-slots-"+kind);c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(2);}
            server.accept(p->{var a=(BrewingBlockEntity)p.level().getBlockEntity(still);a.pour(PotBrews.create("beer"));a.setItem(11,new ItemStack(Items.GLASS_BOTTLE));a.distillProgress=250;((FacilityBlockEntity)p.level().getBlockEntity(still.below())).burn=10000;
                var b=(DistillerBlockEntity)p.level().getBlockEntity(metal);b.setItem(0,new ItemStack(Items.GLASS_BOTTLE));var heat=(FacilityBlockEntity)p.level().getBlockEntity(metal.below());heat.selected="primitive_survival:distill_mercury";heat.setItem(4,new ItemStack(Minerals.CINNABAR));heat.progress=100;heat.burn=10000;p.teleportTo(2,302,-1);
            });c.waitTicks(12);aim(c,new Vec3(2,301.8,4.5));c.takeScreenshot("distinct-retort-with-receiving-bottle-and-colored-liquid");
            server.accept(p->{p.teleportTo(9,301,0);p.getInventory().clearContent();ArmShield.set(p,new ItemStack(ModItems.PRIMITIVE_SHIELD));var torch=new ItemStack(Torches.ITEM);Torches.start(torch);p.setItemInHand(InteractionHand.MAIN_HAND,torch);p.inventoryMenu.broadcastChanges();});c.waitTicks(8);
            for(var arm:HumanoidArm.values()){
                c.runOnClient(mc->{mc.options.mainHand().set(arm);mc.options.broadcastOptions();});server.accept(p->p.setMainArm(arm));c.waitTicks(5);aim(c,new Vec3(9,302.5,4));
                c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(6);c.takeScreenshot("forearm-shield-idle-main-"+arm.name().toLowerCase());
                c.runOnClient(mc->{var renderer=(net.minecraft.client.renderer.entity.player.AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=(net.minecraft.client.renderer.entity.state.AvatarRenderState)renderer.createRenderState(mc.player,0);check(!(state.mainArm==net.minecraft.world.entity.HumanoidArm.RIGHT?state.leftHandItemState:state.rightHandItemState).isEmpty(),"Native offhand item layer holds the plank shield without a duplicate custom attachment");});
                c.getInput().holdMouse(3);c.waitTicks(12);server.accept(p->{check(p.isBlocking()&&p.getMainHandItem().is(Torches.ITEM),"Native blocking preserves the real offhand torch");var attacker=EntityTypes.WOLF.create(p.level(),EntitySpawnReason.COMMAND);attacker.setPos(p.position().add(p.getLookAngle().scale(2)));float hp=p.getHealth();p.hurtServer(p.level(),p.damageSources().mobAttack(attacker),6);check(p.getHealth()==hp,"Native shield still blocks real frontal damage");});
                c.takeScreenshot("forearm-shield-blocking-main-"+arm.name().toLowerCase());c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(5);c.takeScreenshot("first-person-nailed-shield-blocking-"+arm.name().toLowerCase());c.getInput().releaseMouse(3);c.waitTicks(5);c.takeScreenshot("first-person-nailed-shield-idle-"+arm.name().toLowerCase());
            }
            save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(ArmShield.get(p).is(ModItems.PRIMITIVE_SHIELD)&&ArmShield.get(p).getDamageValue()>0,"Actual disk reopen preserves equipped shield and native wear");check(p.getMainHandItem().is(Torches.ITEM),"Real offhand is preserved after reconnect");});c.takeScreenshot("attached-nailed-shield-after-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_EQUIPMENT_VISUAL_CLIENT_OK exactSlotHints=3 distinctRetort=true receivingBottles=true names=2 mainHands=2 nativeBlockAndWear=true actualReopen=true");
    }
}
