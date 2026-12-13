package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.CarcassRenderer;
import dev.primitivesurvival.client.CarcassScreen;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.input.*;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BatSword274ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){c.waitTicks(3);float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    private static int meat(ServerPlayer p){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.GAME_MEAT)).mapToInt(ItemStack::getCount).sum();}
    private static void render(ClientGameTestContext c,int id){c.runOnClient(mc->{var body=(CarcassEntity)mc.level.getEntity(id);check(body!=null,"The actual bat corpse is synchronized");var renderer=(CarcassRenderer)mc.getEntityRenderDispatcher().getRenderer(body);var state=renderer.createRenderState(body,0);try{var field=state.getClass().getDeclaredField("body");field.setAccessible(true);var bat=(BatRenderState)field.get(state);check(!bat.isResting&&!bat.flyAnimationState.isStarted()&&!bat.restAnimationState.isStarted()&&body.supineBat()&&bat.deathTime==0,"The native bat corpse is still, fallen and never hangs from an imaginary ceiling");}catch(Exception e){throw new AssertionError(e);}});}
    private static void harvest(ClientGameTestContext c){c.getInput().pressMouse(3);c.waitFor(mc->mc.gui.screen() instanceof CarcassScreen);c.takeScreenshot("bat-carcass-one-wild-meat-native-menu");c.runOnClient(mc->{var s=(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)mc.gui.screen();var a=(ContainerScreenAccessor)s;var slot=s.getMenu().getSlot(0);var click=new MouseButtonEvent(a.primitive$getLeft()+slot.x+8,a.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));s.mouseClicked(click,false);s.mouseReleased(click);});c.waitTicks(4);c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        var bat=new AtomicReference<Bat>();var body=new AtomicReference<CarcassEntity>();var ids=new ArrayList<UUID>();var victim=new AtomicReference<net.minecraft.world.entity.animal.cow.Cow>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Bat corpses and meteorite swords274");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();for(int x=-10;x<=10;x++)for(int z=-8;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.getInventory().setItem(1,new ItemStack(ModItems.STONE_KNIFE));});
            for(boolean resting:List.of(true,false)){
                int x=resting?-2:2;server.accept(p->{var b=EntityTypes.BAT.create(p.level(),EntitySpawnReason.COMMAND);b.setNoAi(true);b.setNoGravity(true);b.setResting(resting);b.setPos(x+.5,301.2,.5);p.level().addFreshEntity(b);bat.set(b);p.teleportTo(x+.5,301,-2.5);if(p.getMainHandItem().is(ModItems.GAME_MEAT))p.getInventory().setItem(8,p.getInventory().removeItemNoUpdate(p.getInventory().getSelectedSlot()));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword")));p.inventoryMenu.broadcastChanges();});c.waitTicks(16);aim(c,bat.get().getBoundingBox().getCenter());c.getInput().pressMouse(1);world.getServer().waitFor(s->!bat.get().isAlive());
                server.accept(p->{var found=p.level().getEntitiesOfClass(CarcassEntity.class,bat.get().getBoundingBox().inflate(5),e->bat.get().getUUID().equals(e.source()));check(found.size()==1,"An actual C2S kill creates exactly one resting/flying bat corpse");var b=found.getFirst();check(b.getItem(0).is(ModItems.GAME_MEAT)&&b.getItem(0).getCount()==1&&b.getItem(1).isEmpty()&&b.getItem(2).isEmpty(),"The bat has one wild meat and no added hide or bones");body.set(b);ids.add(b.getUUID());p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.teleportTo(x+.5,301,-1.2);p.inventoryMenu.broadcastChanges();});c.waitTicks(45);aim(c,body.get().getBoundingBox().getCenter());render(c,body.get().getId());c.takeScreenshot("bat-corpse-grounded-"+(resting?"previously-resting":"previously-flying"));if(resting){harvest(c);server.accept(p->check(meat(p)==1&&body.get().getItem(0).isEmpty()&&p.getInventory().getItem(1).getDamageValue()==1,"Actual native slot transfer harvests once with one knife wear"));}
            }
            int index=0;for(ItemStack sword:List.of(new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")),new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword")),MeteoricFinish.finish(new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword"))))){
                int mode=index++;server.accept(p->{var v=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);v.setNoAi(true);v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);v.setHealth(100);v.setPos(.5,301,6.5);p.level().addFreshEntity(v);victim.set(v);p.teleportTo(.5,301,3.5);p.setItemInHand(InteractionHand.MAIN_HAND,sword);p.inventoryMenu.broadcastChanges();});c.waitTicks(25);aim(c,new Vec3(.5,302.3,6.5));c.runOnClient(mc->{check(CombatRules.damage(mc.player.getMainHandItem())==8,"The synchronized held iron/meteorite/etched sword has eight base damage");var state=new ItemStackRenderState();new ItemModelResolver(mc.getModelManager()).updateForLiving(state,mc.player.getMainHandItem(),ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,mc.player);check(!state.isEmpty(),"The unchanged approved held sword model is actually baked");});c.takeScreenshot("eight-damage-sword-"+mode);c.getInput().pressMouse(1);c.waitTicks(5);server.accept(p->{check(Math.abs(victim.get().getHealth()-92)<.001,"Actual C2S charged noncritical melee deals exactly eight for each sword variant");victim.get().discard();});
            }
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);server.accept(p->p.teleportTo(2.5,301,-1.2));c.waitTicks(6);render(c,body.get().getId());c.takeScreenshot("bat-corpse-and-sword-after-resource-reload");
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var first=(CarcassEntity)p.level().getEntity(ids.get(0));var second=(CarcassEntity)p.level().getEntity(ids.get(1));check(first!=null&&second!=null&&first.species().equals("minecraft:bat")&&first.getItem(0).isEmpty()&&second.getItem(0).getCount()==1,"Actual disk reopen preserves the harvested and unharvested bat corpses without regranting meat");body.set(second);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.teleportTo(2.5,301,-1.2);p.inventoryMenu.broadcastChanges();});c.waitTicks(8);aim(c,body.get().getBoundingBox().getCenter());render(c,body.get().getId());harvest(c);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(meat(p)==2&&body.get().getItem(0).isEmpty()&&p.getInventory().getItem(1).getDamageValue()==2,"The second saved bat is harvested once, conserving two total meat and two knife wear");});c.takeScreenshot("bat-corpse-harvest-after-disk-reopen");}
        if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris really uses its shader pack");}catch(Exception e){throw new AssertionError(e);}});
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_BAT_SWORD274_OK restingFlyingC2SKills=2 nativeBatCorpseRender=true oneMeatPerBody=true actualKnifeHarvest=true swordsActualC2SDamage8=3 etched=true resourceReload=true diskReopen=true graphics={}",FabricLoader.getInstance().isModLoaded("iris"));
    }
}
