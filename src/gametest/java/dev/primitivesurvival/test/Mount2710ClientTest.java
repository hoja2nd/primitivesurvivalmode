package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Mount2710ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(2);}
    @SuppressWarnings({"rawtypes","unchecked"}) private static void compareNativeBridle(ClientGameTestContext c,int id){c.runOnClient(mc->{try{
        var h=(AbstractHorse)mc.level.getEntity(id);var r=(LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(h);var state=(EquineRenderState)r.createRenderState(h,0);var field=LivingEntityRenderer.class.getDeclaredField("layers");field.setAccessible(true);var layer=((List<?>)field.get(r)).stream().filter(l->l instanceof RopeBridleLayer).findFirst().orElseThrow();var f=RopeBridleLayer.class.getDeclaredField("models");f.setAccessible(true);var models=(RopeBridleLayer.Model[])f.get(layer);var rope=models[((MountVisualState)state).primitive$ropeModel()];rope.setupAnim(state);
        check(rope.root().getInitialPose().equals(((EntityModel)r.getModel()).root().getInitialPose()),"The actual installed bridle has the exact native body scale/offset for horse, donkey and mule");check(rope.root().getChild("body").skipDraw,"Only the head is rendered by the rope layer");
    }catch(ReflectiveOperationException e){throw new AssertionError(e);}});}
    @Override public void runTest(ClientGameTestContext c){
        var owner=new AtomicReference<ServerPlayer>();var horse=new AtomicReference<AbstractHorse>();var last=new AtomicReference<Vec3>();var active=new AtomicBoolean();var wasStanding=new AtomicBoolean();var rears=new AtomicInteger();var travelled=new AtomicReference<Double>(0.0);
        ServerTickEvents.END_SERVER_TICK.register(s->{if(!active.get()||owner.get()==null||owner.get().level().getServer()!=s)return;var h=horse.get();if(h.isStanding()&&!wasStanding.get())rears.incrementAndGet();wasStanding.set(h.isStanding());travelled.set(travelled.get()+h.position().subtract(last.get()).horizontalDistance());last.set(h.position());});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Faster repeated-rearing mount2710");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();owner.set(p);p.setGameMode(GameType.SURVIVAL);for(int x=-20;x<=20;x++)for(int z=-12;z<=240;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(.5,221,.5);h.setYRot(0);h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.225);h.getRandom().setSeed(2710);p.level().addFreshEntity(h);horse.set(h);p.teleportTo(.5,221,-2);Mounts.state(h).capture();p.startRiding(h);Mounts.state(h).begin(p);last.set(h.position());active.set(true);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitFor(mc->mc.player.getVehicle()!=null);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(8);c.takeScreenshot("2710-mount-initial-native-rearing");c.waitTicks(138);c.takeScreenshot("2710-mount-rears-again-during-gallop");c.waitTicks(140);c.takeScreenshot("2710-mount-third-native-rearing");c.waitTicks(67);
            world.getServer().runOnServer(s->{active.set(false);var p=world.getConnection().getServerPlayer();var h=horse.get();check(rears.get()>=3,"The mount performs the initial and at least two later real rearing cycles");check(travelled.get()>110&&Mounts.state(h).riding(),"The faster native gallop covers substantial ground between rearing cycles before taming finishes");PrimitiveSurvival.LOGGER.info("MOUNT2710_GALLOP distance={} rears={} elapsed={} required={} baseSpeed={} buck={}",travelled.get(),rears.get(),Mounts.state(h).elapsed(),Mounts.state(h).required(),h.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue(),MountRules.get().buck());p.stopRiding();h.discard();});c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var h=(AbstractHorse)type.create(p.level(),EntitySpawnReason.COMMAND);h.setTamed(true);h.setNoAi(true);h.setPos(.5,221,4);h.setYRot(180);h.setYBodyRot(180);h.setYHeadRot(180);Mounts.state(h).reins.setItem(0,new ItemStack(ModItems.ROPE));p.level().addFreshEntity(h);horse.set(h);p.teleportTo(.5,221,.5);});c.waitTicks(8);aim(c,horse.get().getEyePosition());compareNativeBridle(c,horse.get().getId());String name=type.toShortString();c.takeScreenshot("2710-"+name+"-native-fitting-rope-only");
                world.getServer().runOnServer(s->horse.get().setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE)));c.waitTicks(5);compareNativeBridle(c,horse.get().getId());c.takeScreenshot("2710-"+name+"-native-fitting-rope-and-saddle");world.getServer().runOnServer(s->horse.get().discard());
            }
        }finally{active.set(false);owner.set(null);}
        PrimitiveSurvival.LOGGER.info("MOUNT2710_CLIENT_OK actualFastGallop=true rearingAtLeast3=true nativeHorseBridleScale=true donkeyMulePreserved=true ropeAndSaddle=true");
    }
}
