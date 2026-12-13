package dev.primitivesurvival.test;
import dev.primitivesurvival.tobacco.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
public final class Cigar2822ClientTest implements FabricClientGameTest {
    public static final List<SoundInstance> STEPS=new java.util.concurrent.CopyOnWriteArrayList<>();
    public static volatile boolean listenWalk;
    public static int oneShots;
    public static void sound(SoundInstance s){if(listenWalk&&Footsteps2823ClientTest.playerStep(s))STEPS.add(s);else if(listenWalk&&(s.getIdentifier().toString().endsWith("horse.step")||s.getIdentifier().toString().endsWith("horse.step_wood")||s.getIdentifier().toString().endsWith("horse.gallop")))oneShots++;}
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static float pitch(SoundInstance s){try{var f=net.minecraft.client.resources.sounds.AbstractSoundInstance.class.getDeclaredField("pitch");f.setAccessible(true);return f.getFloat(s);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static ItemStack burning(Item item){return Tobacco.ignite(item==Tobacco.PIPE?Tobacco.fill(new ItemStack(item)):new ItemStack(item,4));}
    @Override public void runTest(ClientGameTestContext c){
        if(!Boolean.getBoolean("primitive.pipeOnly"))new Tobacco2817ClientTest().runTest(c);
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;var saved=new AtomicReference<ItemStack>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Continuous cigar grip and mounted smoking2822");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);for(var at:BlockPos.betweenClosed(new BlockPos(-8,300,-8),new BlockPos(150,300,12)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();});c.getInput().lookAt(0,0);c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            for(boolean inhale:new boolean[]{false,true})for(var hand:InteractionHand.values()){
                server.accept(p->{p.stopUsingItem();p.setAttached(Tobacco.LOCK,false);p.getInventory().clearContent();p.removeEffect(Tobacco.EFFECT);p.setSprinting(false);p.teleportTo(.5,301,.5);p.setDeltaMovement(Vec3.ZERO);p.setItemInHand(hand,burning(Tobacco.CIGAR));p.inventoryMenu.broadcastChanges();});c.waitTicks(20);if(inhale){c.getInput().holdMouse(3);c.waitTicks(10);}c.runOnClient(mc->{Smoking2821ScreenChecks.frames.clear();Smoking2821ScreenChecks.enabled=true;});
                for(int stage=0;stage<8;stage++){
                    final int n=stage;server.accept(p->{var s=p.getItemInHand(hand);s.set(Tobacco.FUEL,new PipeFuel(23900-n*3000,true,Tobacco.now()));Tobacco.update(s,0);p.inventoryMenu.broadcastChanges();});c.waitTicks(14);c.runOnClient(mc->{check(mc.player.getItemInHand(hand).get(DataComponents.ITEM_MODEL).getPath().equals("cigar_lit_"+n),"Actual S2C selects each shortening stage");check(!inhale||Tobacco.inhaling(mc.player),"Inhalation continues across model updates");check(Pipe2819ClientTest.baked(mc,hand,true)==(inhale?15:5),"The wrapped tip alone switches between weak and bright ember emission");});if(stage==0||stage==3||stage==7)c.takeScreenshot("2822-cigar-grip-and-side-embers-"+hand+"-inhale-"+inhale+"-stage-"+stage);
                }
                c.runOnClient(mc->{Smoking2821ScreenChecks.enabled=false;Smoking2821ScreenChecks.verify("CIGAR_STAGE_CHANGES/"+hand+"/inhale="+inhale);});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(2);c.takeScreenshot("2822-third-person-wrapped-embers-"+hand+"-inhale-"+inhale);c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));if(inhale)c.getInput().releaseMouse(3);c.waitTicks(7);
            }
            for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL))for(var item:new Item[]{Tobacco.PIPE,Tobacco.CIGAR}){
                var mount=new AtomicReference<AbstractHorse>();server.accept(p->{p.stopUsingItem();p.setAttached(Tobacco.LOCK,false);p.getInventory().clearContent();p.removeEffect(Tobacco.EFFECT);p.setSprinting(false);p.teleportTo(.5,301,.5);var h=(AbstractHorse)type.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(.5,301,.5);h.tameWithName(p);h.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));if(h instanceof net.minecraft.world.entity.animal.camel.Camel camel)camel.standUpInstantly();p.level().addFreshEntity(h);p.startRiding(h);mount.set(h);p.setItemInHand(InteractionHand.MAIN_HAND,burning(item));p.inventoryMenu.broadcastChanges();});c.waitTicks(15);c.getInput().lookAt(-90,-25);STEPS.clear();oneShots=0;listenWalk=true;c.getInput().holdKey(o->o.keyUp);c.waitTicks(8);c.getInput().holdMouse(3);c.waitTicks(25);c.runOnClient(mc->check(Tobacco.inhaling(mc.player)&&!mc.player.isSprinting(),"Mounted smoking begins while walking"));
                if(type!=EntityTypes.CAMEL){check(!STEPS.isEmpty()&&STEPS.stream().noneMatch(SoundInstance::isLooping)&&STEPS.stream().allMatch(s->pitch(s)==1F)&&oneShots==0,"Ordinary player footsteps replace walking hooves");c.getInput().releaseKey(o->o.keyUp);c.waitTicks(20);STEPS.clear();c.waitTicks(15);check(STEPS.isEmpty(),"A stationary mount is silent");c.getInput().holdKey(o->o.keyUp);c.waitTicks(30);check(!STEPS.isEmpty(),"Resuming movement resumes ordinary footsteps");}
                listenWalk=false;c.getInput().holdKey(o->o.keySprint);c.waitTicks(10);c.runOnClient(mc->check(Tobacco.inhaling(mc.player)&&mc.player.isSprinting(),"Actual sprint input remains enabled during mounted smoking"));server.accept(p->check(p.isSprinting()&&Tobacco.inhaling(p),"C2S sprint remains active through server use ticks"));c.takeScreenshot("2822-mounted-smoking-sprint-"+type.toString().replace(':','_')+"-"+(item==Tobacco.PIPE?"pipe":"cigar"));server.accept(p->p.stopRiding());c.waitTicks(6);c.runOnClient(mc->check(!mc.player.isSprinting(),"Dismounting immediately restores the on-foot restriction"));c.getInput().releaseKey(o->o.keyUp);c.getInput().releaseKey(o->o.keySprint);c.getInput().releaseMouse(3);c.waitTicks(7);server.accept(p->{p.stopUsingItem();mount.get().discard();});
            }
            Hive2822ClientCases.run(c,server);Honey2822ClientCases.run(c,server);
            server.accept(p->{var s=burning(Tobacco.CIGAR);s.set(Tobacco.FUEL,new PipeFuel(9000,true,Tobacco.now()));Tobacco.update(s,0);p.getInventory().setItem(25,s);saved.set(s.copy());p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.takeScreenshot("2822-partial-cigar-before-save");
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var item=world.getConnection().getServerPlayer().getInventory().getItem(25);check(item.is(Tobacco.CIGAR)&&item.getCount()==4&&Objects.equals(item.get(Cigars.TOKEN),saved.get().get(Cigars.TOKEN))&&Math.abs(Tobacco.fuel(item).remaining(Tobacco.now())-9000)<100,"Native save/load preserves active identity, partial fuel and count");});Hive2822ClientCases.verifySaved(f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer())));Honey2822ClientCases.verifySaved(f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer())));c.takeScreenshot("2822-saved-cigar-reopened");}
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("CIGAR2822_CLIENT_OK allEightStagesBothHandsIdleAndInhale=true noRegrip=true sideEmbers5to15=true mountedSmokingSprintBothItemsAll4=true footRestrictionRetained=true playerWalkingSteps=true knifeWholeHiveAndShearSound=true honeyCombMeadWaxRefiningAndFuel=true diskReopen=true");
    }
}
