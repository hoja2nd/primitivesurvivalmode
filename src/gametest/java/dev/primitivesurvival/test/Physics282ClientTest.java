package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Physics282ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private record Shot(double speed,boolean crit){}
    @Override public void runTest(ClientGameTestContext c){
        var owner=new AtomicReference<UUID>();var shot=new AtomicReference<Shot>();
        ServerEntityEvents.ENTITY_LOAD.register((e,w)->{if(e instanceof AbstractArrow a&&a.getOwner()!=null&&a.getOwner().getUUID().equals(owner.get()))shot.set(new Shot(a.getDeltaMovement().length(),a.isCritArrow()));});
        TestWorldSave save;var bodies=new ArrayList<UUID>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Floating carcasses and faster arrows282");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(var at:BlockPos.betweenClosed(new BlockPos(-4,220,-4),new BlockPos(14,220,15)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);owner.set(p.getUUID());});
            for(var bow:List.of(Archery.LONGBOW,Archery.HORN_BOW)){
                shot.set(null);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();Recipe282Cases.reset(p);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bow));MaterialPouch.get(p).setItem(53,new ItemStack(Archery.ARROW,2));p.inventoryMenu.broadcastChanges();});
                c.waitFor(mc->mc.player.getMainHandItem().is(bow)&&mc.player.getProjectile(mc.player.getMainHandItem()).is(Archery.ARROW));c.getInput().lookAt(new BlockPos(0,241,100));c.getInput().holdKey(o->o.keyUse);c.waitTicks(25);c.takeScreenshot(bow==Archery.LONGBOW?"2866-pouch-arrow-longbow":"2866-pouch-arrow-horn-bow");c.getInput().releaseKey(o->o.keyUse);c.waitFor(mc->shot.get()!=null);
                var launched=shot.get();check(launched.speed()>3.8&&launched.speed()<4.2&&launched.crit(),"Real C2S full draw launches at speed four with native critical flag");world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getMainHandItem().getDamageValue()==1&&p.getInventory().getItem(1).isEmpty()&&MaterialPouch.get(p).getItem(53).getCount()==1,"Actual client shot consumes one pouch arrow and one bow durability");});PrimitiveSurvival.LOGGER.info("ARROW2866_POUCH_SHOT bow={} initialSpeed={} critical={}",bow,launched.speed(),launched.crit());
            }owner.set(null);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var at:BlockPos.betweenClosed(new BlockPos(-3,221,4),new BlockPos(14,225,14)))p.level().setBlock(at,Blocks.WATER.defaultBlockState(),2);int i=0;for(String species:List.of("minecraft:cow","minecraft:turtle","minecraft:dolphin")){var b=Carcasses.TYPE.create(p.level(),EntitySpawnReason.COMMAND);b.species(species);b.setPos(i++*4+.5,221.2,9.5);b.expires=p.level().getGameTime()+12000;b.setItem(0,new ItemStack(Items.EMERALD,3));p.level().addFreshEntity(b);bodies.add(b.getUUID());}p.teleportTo(4.5,227,1.5);p.setNoGravity(true);});c.getInput().lookAt(new BlockPos(4,224,9));c.waitTicks(24);c.takeScreenshot("282-corpses-rising-from-underwater");
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();c.waitTicks(150);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var id:bodies){var b=(CarcassEntity)p.level().getEntity(id);check(b!=null&&!b.isRemoved()&&Math.abs(b.getY()-(226-Math.min(.6,b.getBbHeight()*.55)))<.15&&b.getItem(0).getCount()==3,"Actual disk reopen resumes floating and preserves corpse loot");}});c.getInput().lookAt(new BlockPos(4,225,9));c.waitTicks(8);c.takeScreenshot("282-corpses-floating-at-surface-after-disk-reopen");
            c.runOnClient(mc->{for(var id:bodies){var b=mc.level.entitiesForRendering().iterator();boolean found=false;while(b.hasNext()){var e=b.next();if(e.getUUID().equals(id)){check(e.getY()>225.3&&e.getY()<226,"Server floating position reaches the rendered client");found=true;break;}}check(found,"All floating carcasses are synchronized to the client");}});
        }
        PrimitiveSurvival.LOGGER.info("PHYSICS282_CLIENT_OK realChargedShots2=true speed4=true ammoWearPreserved=true floatingBodies3=true realMidRiseDiskReopen=true clientPositionSync=true");
    }
}
