package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Revision2844ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void shot(ClientGameTestContext c,String name){c.takeScreenshot("2844-"+name);}
    static void hover(ClientGameTestContext c,int menuSlot){c.runOnClient(mc->{var screen=(InventoryScreen)mc.gui.screen();var a=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(menuSlot);double x=(a.primitive$getLeft()+slot.x+8.0)*mc.getWindow().getScreenWidth()/screen.width,y=(a.primitive$getTop()+slot.y+8.0)*mc.getWindow().getScreenHeight()/screen.height;com.mojang.blaze3d.platform.InputConstants.releaseMouse(mc.getWindow(),x,y);mc.mouseHandler.onMove(mc.getWindow().handle(),x,y,0,0);});c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");mc.options.fov().set(50);reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2844");ui.setName("Javelin cheeks and respawn QA2844");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();for(int x=-8;x<=8;x++)for(int z=-5;z<=13;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(0,301,0);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"spawnpoint @s 0 301 0");
                for(int i=0;i<2;i++){var n=Tribes.TYPES.get(i==0?"neanderthal":"pale_tribesman").create(p.level(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(-2+i*4,301,6.5);n.prepareEquipment();n.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);n.setYRot(180);n.yBodyRot=n.yBodyRotO=180;n.setYHeadRot(180);n.yHeadRotO=180;p.level().addFreshEntity(n);}
                for(int i=0;i<Revision2844GameTests.KINDS.size();i++)p.getInventory().setItem(9+i,new ItemStack(Javelins.ITEMS.get(Revision2844GameTests.KINDS.get(i))));var old=new ItemStack(BrewingItems.RESTORATIVE);old.set(ModComponents.HERBAL_DOSE,new HerbalDose(List.of("ginseng"),List.of(new HerbalDose.Effect("minecraft:regeneration",600,0))));p.getInventory().setItem(15,old);p.inventoryMenu.broadcastChanges();
            });world.getConnection().waitForChunksRender();c.waitTicks(12);Revision2838ClientTest.aim(c,new Vec3(0,302,6.5));shot(c,"pale-and-neanderthal-cheek-planes");
            server.accept(p->p.teleportTo(-2,301,3.6));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(-2,302.2,6.5));shot(c,"neanderthal-soft-front-cheeks");server.accept(p->p.teleportTo(-5,301,6.5));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(-2,302.2,6.5));shot(c,"neanderthal-soft-side-cheeks");server.accept(p->p.teleportTo(2,301,3.6));c.waitTicks(5);Revision2838ClientTest.aim(c,new Vec3(2,302.2,6.5));shot(c,"unchanged-pale-cheek-reference");
            server.accept(p->p.setGameMode(GameType.SURVIVAL));c.waitTicks(6);c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);
            for(int i=0;i<6;i++){final int index=i;c.runOnClient(mc->{var stack=mc.player.getInventory().getItem(9+index);var lines=stack.getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL);check(JavelinItem.impactDamage(stack)==Revision2844GameTests.MAX[index]&&lines.stream().anyMatch(l->l.getString().contains("×4"))&&lines.stream().anyMatch(l->l.getString().contains("60%")),"Actual synced maximum and charge tooltip: "+index);});hover(c,9+i);shot(c,"four-times-tooltip-"+Revision2844GameTests.KINDS.get(i));}
            hover(c,15);c.runOnClient(mc->check(mc.player.getInventory().getItem(15).getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL).stream().anyMatch(l->l.getString().contains("1:00")),"Existing30-second bottle displays60 seconds"));shot(c,"saved-regeneration-bottle-one-minute");Revision2838ClientTest.close(c);
            server.accept(p->{p.teleportTo(0,301,0);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Javelins.ITEMS.get("iron")));p.inventoryMenu.broadcastChanges();});c.waitTicks(6);c.getInput().lookAt(0,-35);c.getInput().holdMouse(3);c.waitTicks(23);shot(c,"real-fully-charged-first-person");c.getInput().releaseMouse(3);c.waitTicks(6);server.accept(p->{check(Javelins.payload(p.getMainHandItem()).isEmpty(),"Actual mouse release sends the physical spear");var dart=p.level().getEntitiesOfClass(JavelinEntity.class,p.getBoundingBox().inflate(128)).stream().filter(e->e.getOwner()==p).findFirst().orElseThrow();check(dart.chargeTicks()==20,"Real packet release clamps overcharge to20 ticks");});shot(c,"real-release-empty-launcher");
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.setHealth(10);p.getInventory().setItem(0,p.getInventory().getItem(15).copy());p.getInventory().setItem(15,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitTicks(6);c.getInput().holdMouse(3);c.waitTicks(35);c.getInput().releaseMouse(3);server.accept(p->{check(p.hasEffect(MobEffects.REGENERATION)&&p.getEffect(MobEffects.REGENERATION).getDuration()>1170,"Real old-bottle drink applies60-second regeneration");p.removeAllEffects();p.setHealth(20);p.getFoodData().setFoodLevel(6);long now=p.level().getServer().overworld().getGameTime();p.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now+100,1000)));});c.waitFor(mc->DelayedDamage.pending(mc.player)==1000);shot(c,"old-life-debt-before-death");
            server.accept(p->p.hurtServer(p.level(),p.damageSources().genericKill(),10000));c.waitFor(mc->mc.player.isDeadOrDying());shot(c,"native-death-with-future-debt");c.runOnClient(mc->mc.player.respawn());c.waitFor(mc->mc.player!=null&&!mc.player.isDeadOrDying());c.waitTicks(120);server.accept(p->{check(p.getHealth()==20&&DelayedDamage.pending(p)==0,"Actual native respawn survives beyond the old lethal deadline");p.getFoodData().setFoodLevel(6);long now=p.level().getServer().overworld().getGameTime();p.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now+400,4)));});shot(c,"native-respawn-no-second-death");c.waitFor(mc->DelayedDamage.pending(mc.player)==4);shot(c,"living-debt-before-real-reopen");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getHealth()==20&&DelayedDamage.pending(p)==4,"Surviving world save/reopen retains unpaid damage");p.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(s.overworld().getGameTime(),4)));});c.waitFor(mc->mc.player.getHealth()==16&&DelayedDamage.pending(mc.player)==0);c.waitTicks(12);world.getServer().runOnServer(s->check(world.getConnection().getServerPlayer().getHealth()==16,"Reopened living debt pays exactly once"));shot(c,"living-reopened-debt-paid-once");
        }
        Revision2844Proof.write();PrimitiveSurvival.LOGGER.info("REVISION2844_CLIENT_OK actualTooltips6=true realThrow=true oldBottle60Seconds=true softCheeks=true nativeDeathRespawn=true oldDeadlineSurvived=true livingDebtDiskReopenPaysOnce=true");
    }
}
