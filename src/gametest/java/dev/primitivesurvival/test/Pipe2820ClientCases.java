package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tobacco.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
public final class Pipe2820ClientCases {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    public static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        c.runOnClient(mc->{mc.options.bobView().set(true);mc.options.setCameraType(CameraType.FIRST_PERSON);});
        for(var hand:InteractionHand.values()){
            server.accept(p->{p.stopUsingItem();p.setAttached(Tobacco.LOCK,false);p.removeEffect(Tobacco.EFFECT);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.teleportTo(.5,301,20.5);p.setDeltaMovement(Vec3.ZERO);p.setItemInHand(hand,Tobacco.ignite(Tobacco.fill(new ItemStack(Tobacco.PIPE))));p.inventoryMenu.broadcastChanges();});c.getInput().lookAt(0,0);c.waitTicks(15);c.getInput().holdMouse(3);c.waitTicks(10);Pipe2820PoseChecks.frames.clear();Pipe2820PoseChecks.enabled=true;var arms=new ArrayList<float[]>();c.getInput().holdKey(o->o.keyUp);
            for(int t=0;t<12;t++){c.waitTicks(3);c.runOnClient(mc->{var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=(AvatarRenderState)renderer.createRenderState(mc.player,0);var model=(PlayerModel)renderer.getModel();model.setupAnim(state);var arm=model.getArm(hand.asArm(mc.player.getMainArm()));arms.add(new float[]{arm.x,arm.y,arm.z,arm.xRot,arm.yRot,arm.zRot});check(mc.player.isUsingItem()&&mc.player.walkAnimation.speed()>.01,"Actual inhale continues through real W walking");});if(t==3||t==9)c.takeScreenshot("2820-steady-smoking-hand-"+hand+"-walk-"+t);}
            c.getInput().releaseKey(o->o.keyUp);Pipe2820PoseChecks.enabled=false;Pipe2820PoseChecks.verify();var initial=arms.getFirst();for(var a:arms)for(int i=0;i<6;i++)check(Math.abs(initial[i]-a[i])<.0001,"The third-person pipe arm does not inherit walking swing");c.getInput().releaseMouse(3);c.waitTicks(7);
        }
        server.accept(p->{p.removeEffect(Tobacco.EFFECT);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();var pipe=Tobacco.ignite(Tobacco.fill(new ItemStack(Tobacco.PIPE)));pipe.set(Tobacco.FUEL,new PipeFuel(100,true,Tobacco.now()));p.setItemInHand(InteractionHand.MAIN_HAND,pipe);p.getInventory().setItem(20,new ItemStack(Tobacco.POWDER,2));p.getInventory().setItem(21,new ItemStack(ModItems.EMBER));p.inventoryMenu.broadcastChanges();});c.waitTicks(4);c.getInput().holdMouse(3);c.waitTicks(35);server.accept(p->check(Tobacco.fuel(p.getMainHandItem()).remaining(Tobacco.now())==0&&p.getAttachedOrElse(Tobacco.LOCK,false)&&!p.isUsingItem()&&p.getInventory().getItem(20).getCount()==2&&p.getInventory().getItem(21).is(ModItems.EMBER),"Actual held right-click after exhaustion neither fills nor lights nor spends owned materials"));c.takeScreenshot("2820-exhausted-held-use-stays-empty");c.getInput().releaseMouse(3);c.waitTicks(7);server.accept(p->check(!p.getAttachedOrElse(Tobacco.LOCK,false),"Actual mouse release clears the exhaust latch"));c.getInput().pressMouse(3);c.waitTicks(6);server.accept(p->check(Tobacco.fuel(p.getMainHandItem()).units()==12000&&!Tobacco.lit(p.getMainHandItem())&&p.getInventory().getItem(20).getCount()==1,"Fresh click fills only after release"));c.getInput().pressMouse(3);c.waitTicks(6);server.accept(p->check(Tobacco.lit(p.getMainHandItem())&&p.getInventory().getItem(21).isEmpty(),"Another fresh click lights the refilled pipe"));c.takeScreenshot("2820-fresh-clicks-refill-and-ignite-after-release");
        PrimitiveSurvival.LOGGER.info("PIPE2820_CLIENT_OK actualWalkingSteadyBothHands=true thirdPersonNoSwing=true heldExhaustionNoRefillOrIgnite=true actualReleaseAndFreshClicks=true");
    }
}
