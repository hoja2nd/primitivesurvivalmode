package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.entities.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Real local player mouse blocks against an autonomous aurochs, including retreat and counterattacks. */
public final class AurochsShieldClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void face(ClientGameTestContext c,WildAnimal mob){var angles=new float[2];c.runOnClient(mc->{var animal=mc.level.getEntity(mob.getId());var delta=animal.getEyePosition().subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));angles[1]=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()));});c.getInput().lookAt(angles[0],angles[1]);}
    private static String trace(ServerPlayer p,WildAnimal a){var b=AnimalBrain.get(a);var goals=((AnimalBrainAccess)(Object)a).primitive$goals();return "state="+b.state()+" focus="+(b.focus()==p)+" target="+(a.getTarget()==p)+" range="+a.isWithinMeleeAttackRange(p)+" sight="+a.getSensing().hasLineOfSight(p)+" gap="+a.distanceTo(p)+" navDone="+a.getNavigation().isDone()+" wanted="+a.getMoveControl().hasWanted()+" melee="+goals.getAvailableGoals().stream().filter(g->g.getGoal() instanceof MeleeAttackGoal).map(g->g.isRunning()).toList()+" a="+a.position()+" hp="+p.getHealth()+" shield="+p.getOffhandItem().getDamageValue()+" blocking="+p.isBlocking();}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);mc.options.fov().set(70);mc.options.setCameraType(CameraType.FIRST_PERSON);});
        var active=new AtomicReference<WildAnimal>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Aurochs shield sustained combat264");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);p.setHealth(200);p.teleportTo(.5,301,.5);p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_KNIFE));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));for(int x=-25;x<=25;x++)for(int z=-40;z<=30;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.inventoryMenu.broadcastChanges();});c.waitTicks(12);
            for(var difficulty:List.of(Difficulty.PEACEFUL,Difficulty.NORMAL)){
                server.accept(p->{p.teleportTo(.5,301,.5);p.setDeltaMovement(Vec3.ZERO);p.setHealth(200);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"difficulty "+difficulty.name().toLowerCase(Locale.ROOT));var a=Wildlife.TYPES.get("aurochs").create(p.level(),EntitySpawnReason.COMMAND);a.setPos(.5,301,10.5);a.setYRot(180);a.setYHeadRot(180);a.setPersistenceRequired();p.level().addFreshEntity(a);active.set(a);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.level.getEntity(active.get().getId())!=null);face(c,active.get());c.getInput().holdMouse(3);
                for(int tick=0;tick<180;tick+=10){c.waitTicks(10);face(c,active.get());int at=tick;server.accept(p->PrimitiveSurvival.LOGGER.info("AUROCHS_SHIELD_REPRO mode={} tick={} {}",difficulty,at,trace(p,active.get())));if(tick==60||tick==160)c.takeScreenshot("aurochs-blocking-"+difficulty+"-"+tick);}
                int[] previousWear={0};server.accept(p->{previousWear[0]=p.getOffhandItem().getDamageValue();check(active.get().getBoundingBox().inflate(.3,0,.3).intersects(p.getBoundingBox()),"Aurochs must approach beyond the outer melee boundary after a block: "+trace(p,active.get()));check(previousWear[0]>=3,"Autonomous aurochs repeatedly hits the real held shield: "+trace(p,active.get()));});
                c.getInput().holdKey(o->o.keyDown);c.waitTicks(25);c.getInput().releaseKey(o->o.keyDown);face(c,active.get());c.waitTicks(70);
                server.accept(p->{check(p.getOffhandItem().getDamageValue()>previousWear[0],"After blocking and retreat, native pursuit resumes more attacks: "+trace(p,active.get()));check(active.get().getTarget()==p,"Shield cannot erase hostile focus");});c.takeScreenshot("aurochs-retreat-and-repeat-"+difficulty);
                for(int i=0;i<3;i++){c.getInput().releaseMouse(3);c.waitTicks(12);face(c,active.get());c.getInput().pressMouse(1);c.waitTicks(4);c.getInput().holdMouse(3);c.waitTicks(45);face(c,active.get());server.accept(p->PrimitiveSurvival.LOGGER.info("AUROCHS_SHIELD_COUNTER mode={} {}",difficulty,trace(p,active.get())));}
                c.getInput().releaseMouse(3);float[] hp={0};int[] hits={0};server.accept(p->hp[0]=p.getHealth());
                for(int i=0;i<6;i++){c.waitTicks(10);server.accept(p->{if(p.getHealth()<hp[0])hits[0]++;hp[0]=p.getHealth();});}
                server.accept(p->{check(hits[0]>=2&&active.get().getTarget()==p,"Lowering the shield receives repeated autonomous hits without walking closer: "+trace(p,active.get()));PrimitiveSurvival.LOGGER.info("AUROCHS_SHIELD_LOWERED mode={} realHealthDrops={} {}",difficulty,hits[0],trace(p,active.get()));});c.takeScreenshot("aurochs-lowered-no-player-approach-"+difficulty);
                server.accept(p->active.get().discard());c.waitTicks(5);
            }
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_AUROCHS_SHIELD_264_OK peacefulAndNormal=true realHeldMouse=true repeatedShieldHits=true retreatAndCounterattacks=true");
    }
}
