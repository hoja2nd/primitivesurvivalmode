package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
final class Mount2818ClientCases {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        server.accept(p->{for(int x=-7;x<=14;x++)for(int z=16;z<=95;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);});
        var active=new AtomicReference<AbstractHorse>();var start=new AtomicReference<Vec3>();var walking=new AtomicReference<Double>();
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            String name=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            server.accept(p->{p.stopRiding();p.setGameMode(GameType.SURVIVAL);p.setSprinting(false);p.getInventory().clearContent();p.teleportTo(3.5,301,18.5);var h=type.create(p.level(),EntitySpawnReason.COMMAND);h.setNoAi(true);h.setPos(3.5,301,22.5);p.level().addFreshEntity(h);active.set(h);p.inventoryMenu.broadcastChanges();PrimitiveSurvival.LOGGER.info("MOUNT2818_SPAWN species={} id={} baby={} tame={} hp={}",name,h.getId(),h.isBaby(),h.isTamed(),h.getHealth());});c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(8);aim(c,active.get().position().add(0,.8,0));c.getInput().pressMouse(3);c.waitTicks(4);server.accept(p->check(!p.isPassenger(),"Actual empty-hand right click cannot board unbound wild "+name));c.takeScreenshot("2818-"+name+"-wild-unbound-cannot-board");
            server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Mounts.BOLA,2));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(Mounts.BOLA));c.waitTicks(5);aim(c,active.get().position().add(0,.8,0));c.getInput().pressMouse(3);c.waitTicks(8);server.accept(p->PrimitiveSurvival.LOGGER.info("MOUNT2818_BOLA_TRACE species={} phase={} hp={} held={} player={} mount={}",name,((MountAccess)active.get()).primitive$mountPhase(),active.get().getHealth(),p.getMainHandItem(),p.position(),active.get().position()));c.takeScreenshot("2818-"+name+"-after-actual-bola-throw");c.waitFor(mc->((MountAccess)mc.level.getEntity(active.get().getId())).primitive$mountPhase()==1);server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.teleportTo(3.5,301,20.5);p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,active.get().position().add(0,.8,0));c.getInput().pressMouse(3);c.waitFor(mc->mc.player.isPassenger());server.accept(p->check(Mounts.state(active.get()).galloping(),"Real C2S bola then boarding enters wild gallop: "+name));c.takeScreenshot("2818-"+name+"-actual-bola-allows-wild-boarding");
            server.accept(p->{var h=active.get();h.tameWithName(p);Mounts.state(h).tick();Mounts.state(h).reins.setItem(0,new ItemStack(ModItems.ROPE));Mounts.state(h).tick();h.setEating(false);h.clearStanding();h.setNoAi(false);h.teleportTo(3.5,301,25.5);h.setDeltaMovement(Vec3.ZERO);h.resetFallDistance();});c.runOnClient(mc->{mc.player.getVehicle().snapTo(3.5,301,25.5,0,0);mc.player.getVehicle().setDeltaMovement(Vec3.ZERO);mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);});c.getInput().lookAt(0,0);c.waitTicks(8);server.accept(p->{check(active.get().getControllingPassenger()==p&&!p.isSprinting(),"Tamed reins-equipped mount starts in walk mode");start.set(active.get().position());});
            c.getInput().holdKey(o->o.keyUp);c.waitTicks(30);server.accept(p->{walking.set(active.get().position().distanceTo(start.get()));check(!p.isSprinting()&&walking.get()>.8,"Actual W walks without activating sprint: "+name);start.set(active.get().position());});c.takeScreenshot("2818-"+name+"-W-only-walking");
            c.getInput().holdKey(o->o.keySprint);c.waitTicks(2);c.getInput().releaseKey(o->o.keySprint);c.waitTicks(30);server.accept(p->{double running=active.get().position().distanceTo(start.get());check(p.isSprinting()&&running>walking.get()*1.5,"Native sprint key remains toggled after release and runs faster: "+name+" walk="+walking.get()+" run="+running);PrimitiveSurvival.LOGGER.info("MOUNT2818_INPUT_OK species={} walk30={} sprint32={} sprintToggle={}",name,walking.get(),running,p.isSprinting());});c.takeScreenshot("2818-"+name+"-native-sprint-key-toggled-running");c.getInput().releaseKey(o->o.keyUp);c.waitTicks(5);server.accept(p->{p.stopRiding();active.get().discard();p.setSprinting(false);});c.waitTicks(4);
        }c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
    }
}
