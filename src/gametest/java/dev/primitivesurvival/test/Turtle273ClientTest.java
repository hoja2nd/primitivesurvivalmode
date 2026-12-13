package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.CarcassRenderer;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Turtle273ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void render(ClientGameTestContext c,List<UUID> bodies){c.runOnClient(mc->{for(var id:bodies){var found=java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(),false).filter(e->e.getUUID().equals(id)).findFirst().orElseThrow();var entity=(CarcassEntity)found;var renderer=(CarcassRenderer)mc.getEntityRenderDispatcher().getRenderer(entity);var state=renderer.createRenderState(entity,0);try{var f=state.getClass().getDeclaredField("body");f.setAccessible(true);var body=(net.minecraft.client.renderer.entity.state.TurtleRenderState)f.get(state);var y=state.getClass().getDeclaredField("floorOffset");y.setAccessible(true);check(body.deathTime==0&&body.walkAnimationSpeed==0&&body.isOnLand&&Math.abs(y.getFloat(state)-.02)<1e-6,"Actual extracted turtle carcass pose stays upright, still and grounded for adult/baby");}catch(Exception e){throw new AssertionError(e);}}});}
    @Override public void runTest(ClientGameTestContext c){
        var ids=new ArrayList<UUID>();TestWorldSave save;var source=new AtomicReference<net.minecraft.world.entity.animal.turtle.Turtle>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Upright turtle273");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){p.level().setBlock(new BlockPos(x,299,z),Blocks.STONE.defaultBlockState(),2);p.level().setBlock(new BlockPos(x,300,z),Blocks.SAND.defaultBlockState(),2);}});
            for(boolean baby:List.of(false,true)){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();int x=baby?3:-2;p.teleportTo(x+.5,301,-2.5);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword")));p.inventoryMenu.broadcastChanges();var t=EntityTypes.TURTLE.create(p.level(),EntitySpawnReason.COMMAND);t.setNoAi(true);t.setPos(x+.5,301,.5);t.setBaby(baby);t.setHealth(1);t.setYRot(35);p.level().addFreshEntity(t);source.set(t);});c.waitTicks(8);float[] a=new float[2];c.runOnClient(mc->{var d=source.get().position().add(0,baby?.06:.2,0).subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);c.getInput().pressMouse(1);world.getServer().waitFor(s->!source.get().isAlive());
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var bodies=p.level().getEntitiesOfClass(CarcassEntity.class,source.get().getBoundingBox().inflate(3),e->source.get().getUUID().equals(e.source()));check(baby||bodies.size()==1,"Native adult death creates exactly one carcass");var body=baby?Carcasses.create(p.level(),source.get()):bodies.getFirst();if(baby)check(bodies.isEmpty()&&body.isEmpty(),"Native babies do not drop a body; an explicitly empty baby fixture verifies its supported rendering without changing loot");ids.add(body.getUUID());});c.waitTicks(2);c.runOnClient(mc->{var t=mc.level.getEntity(source.get().getId());if(t instanceof net.minecraft.world.entity.animal.turtle.Turtle turtle){var renderer=(net.minecraft.client.renderer.entity.TurtleRenderer)mc.getEntityRenderDispatcher().getRenderer(turtle);check(renderer.createRenderState(turtle,0).deathTime==0,"The native dying turtle also omits its death roll");}});c.takeScreenshot("turtle-upright-native-death-"+(baby?"baby":"adult"));c.waitTicks(25);render(c,ids);c.takeScreenshot("turtle-upright-grounded-carcass-"+(baby?"baby":"adult"));
            }
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);render(c,ids);c.takeScreenshot("upright-turtles-after-reload");
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();c.waitTicks(8);render(c,ids);c.takeScreenshot("upright-turtles-after-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_TURTLE273_OK actualC2SKills=2 nativeAdultConversion=1 emptyBabyFixture=1 adultBaby=true nativeDeathUpright=true groundedUprightCarcass=true renderState=true reload=true diskReopen=true");
    }
}
