package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
public final class Trader2815ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    private static void click(ClientGameTestContext c,int slot){c.runOnClient(mc->{var s=mc.player.containerMenu.getSlot(slot);var view=(ContainerScreenAccessor)mc.gui.screen();var e=new MouseButtonEvent(view.primitive$getLeft()+s.x+8,view.primitive$getTop()+s.y+8,new MouseButtonInfo(3,0));mc.gui.screen().mouseClicked(e,false);mc.gui.screen().mouseReleased(e);});c.waitTicks(5);}
    private static void held(ClientGameTestContext c,UUID id,ItemStack weapon){c.waitFor(mc->{for(var e:mc.level.entitiesForRendering())if(e.getUUID().equals(id)&&e instanceof LivingEntity n)return ItemStack.matches(n.getMainHandItem(),weapon);return false;});}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var live=new AtomicReference<WanderingTrader>();var id=new AtomicReference<UUID>();var bodyId=new AtomicReference<UUID>();ItemStack sword;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Trader actual inventory weapon2815");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();sword=Sharpening.finish(new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")));sword.setDamageValue(27);sword.set(DataComponents.CUSTOM_NAME,Component.literal("Trader edge2815"));java.util.function.Consumer<java.util.function.Consumer<net.minecraft.server.level.ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();for(int x=0;x<18;x++)for(int z=0;z<12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(3.5,301,3.5);var n=Trader2815GameTests.fixture(p.level(),new Vec3(3.5,301,6));live.set(n);id.set(n.getUUID());});c.waitTicks(12);aim(c,new Vec3(3.5,302,6));c.getInput().pressMouse(3);c.waitFor(mc->mc.player.containerMenu instanceof TradeMenu);
            server.accept(p->{check(p.containerMenu instanceof TradeMenu,"Actual native right click opens the owned trader inventory");Trader2815GameTests.state(live.get()).stock().setItem(4,sword.copy());p.containerMenu.broadcastChanges();});c.waitTicks(12);held(c,id.get(),new ItemStack(ModItems.IRON_KNIFE));c.takeScreenshot("2815-owned-shop-keeps-hand-and-superior-stock-stable");
            click(c,TradeMenu.NPC_START+4);server.accept(p->{var menu=(TradeMenu)p.containerMenu;check(ItemStack.matches(menu.take.getItem(0),sword)&&live.get().getMainHandItem().is(ModItems.IRON_KNIFE),"Real C2S proposal retains exact named sharpened stack in escrow");});c.takeScreenshot("2815-actual-escrow-preserves-named-sharpened-upgrade");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(10);held(c,id.get(),sword);server.accept(p->{var n=live.get();check(Trader2815GameTests.state(n).stock().countItem(ModItems.IRON_KNIFE)==1&&ItemStack.matches(n.getMainHandItem(),sword),"Cancellation returns the original goods, selects the strongest and stores exactly one dagger");});c.takeScreenshot("2815-client-synchronized-strongest-weapon-original-dagger-stowed");
            server.accept(p->{var n=live.get();var target=EntityTypes.PIG.create(p.level(),EntitySpawnReason.COMMAND);target.setPos(n.position().add(.7,0,0));target.setNoAi(true);p.level().addFreshEntity(target);n.setTarget(target);var goal=((dev.primitivesurvival.entities.AnimalBrainAccess)n).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(MeleeAttackGoal.class::isInstance).map(MeleeAttackGoal.class::cast).findFirst().orElseThrow();float before=target.getHealth();goal.start();goal.tick();check(before-target.getHealth()>=CombatRules.damage(sword),"The real native melee goal deals damage with the selected stack");goal.stop();target.discard();n.setTarget(null);});c.waitTicks(6);c.takeScreenshot("2815-native-melee-with-selected-sharpened-longsword");
            server.accept(p->{p.setGameMode(GameType.CREATIVE);var n=Trader2815GameTests.fixture(p.level(),new Vec3(9.5,301,6));var s=Trader2815GameTests.state(n).stock();s.setItem(16,sword.copy());Trader2815GameTests.state(n).prepare();n.hurtServer(p.level(),n.damageSources().genericKill(),10000);var body=p.level().getEntitiesOfClass(CarcassEntity.class,n.getBoundingBox().inflate(5),b->n.getUUID().equals(b.source())).getFirst();bodyId.set(body.getUUID());check(ItemStack.matches(body.getItem(0),sword)&&body.countItem(ModItems.IRON_KNIFE)==1,"The selected weapon and stored original both survive real death");p.teleportTo(9.5,301,3.5);});c.waitTicks(12);aim(c,new Vec3(10.1,301.2,6));c.getInput().pressMouse(3);c.waitFor(mc->mc.gui.screen() instanceof CorpseInventoryScreen);c.takeScreenshot("2815-selected-weapon-and-original-dagger-in-corpse-inventory");click(c,0);c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(6);server.accept(p->check(((CarcassEntity)p.level().getEntity(bodyId.get())).getItem(0).isEmpty(),"Native corpse slot click removes only the chosen weapon"));
            if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Shader active for trader verification");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=(WanderingTrader)p.level().getEntity(id.get());check(n!=null&&ItemStack.matches(n.getMainHandItem(),sword)&&Trader2815GameTests.state(n).stock().countItem(ModItems.IRON_KNIFE)==1,"Real disk reopen preserves selected stack and the stored dagger");var body=(CarcassEntity)p.level().getEntity(bodyId.get());check(body!=null&&body.getItem(0).isEmpty()&&body.countItem(ModItems.IRON_KNIFE)==1,"Disk reopen preserves looted selected weapon and original corpse inventory");});held(c,id.get(),sword);c.takeScreenshot("2815-disk-reopen-preserves-upgrade-wear-and-original-items");}
        PrimitiveSurvival.LOGGER.info("TRADER2815_CLIENT_OK actualShopAndEscrowPackets=true selectedSharpenedStackSync=true originalDaggerPreserved=true nativeMeleeDamage=true corpseAndActualLoot=true realDiskReopen=true");
    }
}
