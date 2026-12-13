package dev.primitivesurvival.test;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.client.MountVisualState;
import java.util.*;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.client.model.animal.equine.AbstractEquineModel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
public final class Equine2821ClientCases {
    public static volatile boolean recordSteps;
    public static final List<Float> PITCHES=new java.util.concurrent.CopyOnWriteArrayList<>();
    public static void sound(SoundInstance s){String id=s.getIdentifier().toString();if(recordSteps&&Footsteps2823ClientTest.playerStep(s)){try{var field=net.minecraft.client.resources.sounds.AbstractSoundInstance.class.getDeclaredField("pitch");field.setAccessible(true);PITCHES.add(field.getFloat(s));}catch(ReflectiveOperationException error){throw new AssertionError(error);}}}
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    public static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        var wild=new AtomicReference<AbstractHorse>();double[] start={0,0};float[] yaw={0};server.accept(p->{p.getInventory().clearContent();p.teleportTo(10.5,301,38.5);var h=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(10.5,301,30.5);h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.22);h.getRandom().setSeed(2821);p.level().addFreshEntity(h);h.setLastHurtByMob(p);wild.set(h);});c.waitTicks(30);server.accept(p->{var h=wild.get();check(EquineFlee.active(h),"Actual wild horse flees the nearby survival player");start[0]=h.getX();start[1]=h.getZ();yaw[0]=h.getYRot();});for(int i=0;i<12;i++){c.waitTicks(5);server.accept(p->{var h=wild.get();check(Math.abs(net.minecraft.util.Mth.wrapDegrees(h.getYRot()-yaw[0]))<=30.01,"Actual fleeing yaw changes by at most six degrees per tick");yaw[0]=h.getYRot();h.setEating(true);check(!h.isEating()&&h.getSpeed()<=EquineFlee.pace(h)+.0001,"Actual fleeing horse cannot graze or exceed the controlled gallop");});}server.accept(p->{var h=wild.get();check(Math.hypot(h.getX()-start[0],h.getZ()-start[1])>2,"Controlled fleeing still physically escapes instead of merely turning in place");});c.takeScreenshot("2821-wild-horse-smooth-escape-no-grazing");server.accept(p->wild.get().discard());
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            server.accept(p->{p.stopRiding();p.setSprinting(false);p.teleportTo(.5,301,40.5);var h=(AbstractHorse)type.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(.5,301,40.5);h.tameWithName(p);h.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));p.level().addFreshEntity(h);wild.set(h);p.startRiding(h);});c.waitTicks(12);c.getInput().lookAt(-90,0);c.runOnClient(mc->{mc.player.setSprinting(false);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});PITCHES.clear();recordSteps=true;c.getInput().holdKey(o->o.keyUp);c.waitTicks(35);recordSteps=false;c.getInput().releaseKey(o->o.keyUp);check(!PITCHES.isEmpty()&&PITCHES.stream().allMatch(p->p==1F),"Actual walking uses player footsteps at native pitch1: "+type+" "+PITCHES);
            c.runOnClient(mc->{var h=(AbstractHorse)mc.player.getVehicle();var renderer=(LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(h);var state=(EquineRenderState)renderer.createRenderState(h,0);var visual=(MountVisualState)state;check(state.isRidden&&visual.primitive$slowWalkHead(),"Actual ridden walking render state selects the slower head phase");var model=(AbstractEquineModel)renderer.getModel();state.eatAnimation=state.standAnimation=state.feedingAnimation=0;state.walkAnimationSpeed=.6F;String[] legs={"left_hind_leg","right_hind_leg","left_front_leg","right_front_leg"};for(float phase:new float[]{0,2,4,6,8,10,12,14,16}){state.walkAnimationPos=phase;visual.primitive$slowWalkHead(false);model.setupAnim(state);float head=model.root().getChild("head_parts").xRot;float[] original=new float[4];for(int i=0;i<4;i++)original[i]=model.root().getChild(legs[i]).xRot;visual.primitive$slowWalkHead(true);model.setupAnim(state);float expected=(net.minecraft.util.Mth.cos(phase*.4F)-net.minecraft.util.Mth.cos(phase*.8F))*.15F*.6F;check(Math.abs(model.root().getChild("head_parts").xRot-head-expected)<.00001,"Native head nod frequency is halved");for(int i=0;i<4;i++)check(original[i]==model.root().getChild(legs[i]).xRot,"Only the head changes; all native leg angles remain exact");}mc.player.setSprinting(true);check(!((MountVisualState)renderer.createRenderState(h,0)).primitive$slowWalkHead(),"Sprint retains native head animation");mc.player.setSprinting(false);});c.takeScreenshot("2821-ridden-walk-slower-head-and-hoof-"+type.toString().replace(':','_'));server.accept(p->{p.stopRiding();wild.get().discard();});c.waitTicks(5);
        }c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("EQUINE2821_CLIENT_OK actualWildEscape=true noGrazing=true yawAndSpeedLimited=true riddenHeadHalfFrequencyAll3=true nativeLegsExact=true actualPlayerStepPitch1=true");
    }
}
