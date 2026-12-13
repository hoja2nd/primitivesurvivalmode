package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class Weapons289ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] angles=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angles[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(angles[0],angles[1]);c.waitTicks(3);}
    private static void click(ClientGameTestContext c){c.getInput().holdMouse(3);c.waitTicks(3);c.getInput().releaseMouse(3);c.waitTicks(5);}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static int coins(ServerPlayer p){int n=0;for(var bag:List.of(p.getInventory(),MaterialPouch.get(p)))for(int i=0;i<bag.getContainerSize();i++)if(bag.getItem(i).is(Minerals.GOLD_COIN))n+=bag.getItem(i).getCount();return n;}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;UUID[] hired={null};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Weapon priority projectile edges fragment prices wild horse289");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{Recipe282Cases.reset(p);p.setGameMode(GameType.SURVIVAL);for(var at:BlockPos.betweenClosed(new BlockPos(-8,220,-8),new BlockPos(18,226,18)))p.level().setBlock(at,(at.getY()==220?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);p.teleportTo(.5,221,6.5);});
            var target=new AtomicReference<TribeNpc>();float[] hp={0};
            for(int kind=0;kind<3;kind++){
                int npcKind=kind;server.accept(p->{var n=Mercenary288Cases.npc(p.level(),npcKind==1,.5,221,3.5);n.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);n.setHealth(1000);if(npcKind==2)n.employ(p.getUUID(),0);target.set(n);});
                for(var hand:InteractionHand.values())for(var weapon:List.of(Archery.LONGBOW,Archery.HORN_BOW,Javelins.ITEMS.get("stone"),Mounts.BOLA)){
                    server.accept(p->{p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(weapon,weapon==Mounts.BOLA?2:1));p.getInventory().setItem(2,new ItemStack(Archery.ARROW,32));p.teleportTo(.5,221,6.5);var n=target.get();n.setPos(.5,221,3.5);n.setDeltaMovement(Vec3.ZERO);hp[0]=n.getHealth();p.inventoryMenu.broadcastChanges();});c.waitTicks(15);aim(c,new Vec3(npcKind==1?1.08:.94,222.05,3.5));c.runOnClient(mc->check(mc.hitResult instanceof EntityHitResult hit&&hit.getEntity().getId()==target.get().getId(),"Actual crosshair selects visible arm edge"));
                    c.getInput().holdMouse(3);c.waitTicks(weapon==Mounts.BOLA?2:25);c.runOnClient(mc->{check(mc.gui.screen()==null,"Actual NPC right click never opens trade/command while holding use weapon");if(weapon!=Mounts.BOLA)check(mc.player.isUsingItem(),"Actual mouse input charges weapon while pointing at NPC");});
                    c.takeScreenshot("289-npc-"+npcKind+"-"+hand+"-"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(weapon).getPath()+"-weapon-priority");c.getInput().releaseMouse(3);c.waitTicks(10);server.accept(p->{check(p.containerMenu==p.inventoryMenu&&target.get().getHealth()<hp[0],"Actual shot hits visible NPC arm and keeps normal inventory menu");if(weapon==Mounts.BOLA)check(p.getItemInHand(hand).getCount()==1,"One bola is consumed exactly once");});
                }server.accept(p->target.get().discard());
            }
            var horse=new AtomicReference<AbstractHorse>();server.accept(p->{p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setNoAi(true);h.setPos(.5,221,3.5);h.setHealth(h.getMaxHealth()-2);p.level().addFreshEntity(h);horse.set(h);p.teleportTo(.5,221,6.5);});c.waitTicks(12);aim(c,new Vec3(.5,222,3.5));
            for(var item:List.of(Items.AIR,Items.APPLE,Items.WHEAT,Items.LEAD)){float[] health={0};int[] temper={0};server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,item==Items.AIR?ItemStack.EMPTY:new ItemStack(item,3));p.inventoryMenu.broadcastChanges();health[0]=horse.get().getHealth();temper[0]=horse.get().getTemper();});c.waitTicks(5);click(c);server.accept(p->{check(p.getVehicle()==null&&!horse.get().isStanding()&&!horse.get().isEating()&&horse.get().getHealth()==health[0]&&horse.get().getTemper()==temper[0]&&(item==Items.AIR||p.getMainHandItem().getCount()==3),"Actual unbound wild horse right click has no riding/feeding/anger/leash action");});c.takeScreenshot("289-wild-horse-inert-"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath());}
            server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Mounts.BOLA));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);aim(c,new Vec3(.5,222,3.5));click(c);c.waitTicks(8);server.accept(p->check(Mounts.state(horse.get()).captured(),"Actual bola use while targeting wild horse captures it"));c.takeScreenshot("289-wild-horse-real-bola-capture");click(c);c.waitTicks(6);server.accept(p->check(p.getVehicle()==horse.get()&&Mounts.state(horse.get()).riding(),"Bound horse boards and begins normal taming through actual click"));c.takeScreenshot("289-bound-horse-allows-real-boarding");server.accept(p->{p.stopRiding();Mounts.state(horse.get()).tick();horse.get().setPos(.5,221,3.5);horse.get().clearStanding();p.teleportTo(.5,221,6.5);});c.waitTicks(8);aim(c,new Vec3(.5,222,3.5));click(c);server.accept(p->check(p.getVehicle()==null,"Dismounted wild horse does not remount without another bola"));c.takeScreenshot("289-unbound-remount-is-inert");server.accept(p->{horse.get().tameWithName(p);horse.get().clearStanding();});c.waitTicks(8);click(c);server.accept(p->check(p.getVehicle()==horse.get(),"Tamed horse remains normally interactable and rideable"));c.takeScreenshot("289-tamed-horse-still-boards");server.accept(p->{p.stopRiding();horse.get().discard();});
            var armor=new AtomicReference<TribeNpc>();String[] metals={"iron","bronze","brass","gold","meteoric_iron"};int[] expected={67,67,64,84,1450};
            for(int i=0;i<metals.length;i++){String metal=metals[i];int price=expected[i];server.accept(p->{p.teleportTo(.5,221,6.5);p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);MaterialPouch.get(p).clearContent();for(int cell=0;cell<30;cell++)MaterialPouch.get(p).setItem(cell,new ItemStack(Minerals.GOLD_COIN,64));var before=p.level().getEntitiesOfClass(TribeNpc.class,p.getBoundingBox().inflate(12)).stream().map(Entity::getUUID).toList();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"primitive test armored_tribesman "+metal);var n=p.level().getEntitiesOfClass(TribeNpc.class,p.getBoundingBox().inflate(12),e->!before.contains(e.getUUID())).getFirst();n.setNoAi(true);n.setPos(.5,221,3.5);TribeLoadouts.enforce(n);armor.set(n);check(Mercenaries.price(n).total()==price,"Exact authoritative fragment-derived price for "+metal);p.inventoryMenu.broadcastChanges();});c.waitTicks(10);aim(c,new Vec3(.5,222.2,3.5));click(c);c.waitFor(mc->mc.gui.screen() instanceof TribeTradeScreen);c.clickScreenButton("용병");c.waitFor(mc->mc.gui.screen() instanceof MercenaryScreen);c.runOnClient(mc->check(((MercenaryMenu)mc.player.containerMenu).price()==price,"Actual synced price includes chosen metal armor"));c.takeScreenshot("289-fragment-priced-"+metal+"-"+price);c.clickScreenButton("고용하기");c.waitFor(mc->mc.player.containerMenu instanceof MercenaryMenu m&&m.state()==1);server.accept(p->check(coins(p)==1920-price&&armor.get().hired(),"Real C2S recruitment deducts exact displayed fragment price"));c.takeScreenshot("289-hired-"+metal+"-exact-charge");close(c);if(i<4)server.accept(p->{Mercenaries.dismiss(armor.get());armor.get().discard();});else server.accept(p->hired[0]=armor.get().getUUID());}
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=(TribeNpc)p.level().getEntity(hired[0]);check(n!=null&&p.getUUID().equals(n.employer())&&Mercenaries.price(n).total()==1450&&n.getMainHandItem().is(dev.primitivesurvival.metallurgy.MeteoricIron.ITEMS.get("meteoric_iron_knife")),"Real disk reopen retains valid meteorite weapon, armor content and ownership");MercenaryMenu.open(p,n);});c.waitFor(mc->mc.gui.screen() instanceof MercenaryScreen);c.takeScreenshot("289-fragment-price-and-owner-after-disk-reopen");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(Exception e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("WEAPONS289_CLIENT_OK weaponPriorityRealMouse=true actualProjectileArmHits=true bothHands=true allThreeNpcRoles=true untiedWildHorseInert=true realBolaBoarding=true tamedStillBoards=true fiveMetalPrices=true realExactCharges=true realDiskReopen=true");
    }
}
