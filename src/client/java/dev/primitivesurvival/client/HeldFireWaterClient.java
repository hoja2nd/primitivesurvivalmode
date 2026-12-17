package dev.primitivesurvival.client;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.client.mixin.HeldFireRendererAccess;
import dev.primitivesurvival.fire.*;
import java.lang.reflect.Proxy;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
/** Query the actual third-person renderer/item transforms even while the camera is first person. */
public final class HeldFireWaterClient {
    private static boolean sampling;private static Vec3 captured;
    private static final SubmitNodeCollector DISCARD=(SubmitNodeCollector)Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),new Class<?>[]{SubmitNodeCollector.class},(proxy,method,args)->method.getReturnType().isInstance(proxy)?proxy:null);
    public static boolean capture(PoseStack pose,Vector3f root,float height,float amount,float phase){
        if(!sampling)return false;var center=pose.last().pose().transformPosition(root,new Vector3f());float scale=pose.last().pose().transformDirection(1,0,0,new Vector3f()).length();float flicker=1+.025F*(float)Math.sin(phase*1.7);captured=new Vec3(center.x,center.y+.25*height*amount*scale*flicker,center.z);return true;
    }
    public static Vec3 point(Minecraft mc,InteractionHand hand){
        if(mc.player==null||mc.level==null)return null;var renderer=(LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=(AvatarRenderState)renderer.createRenderState(mc.player,1);var model=(PlayerModel)renderer.getModel();var arm=hand.asArm(state.mainArm);var item=arm==HumanoidArm.RIGHT?state.rightHandItemState:state.leftHandItemState;if(item.isEmpty())return null;
        var pose=new PoseStack();var offset=renderer.getRenderOffset(state);pose.translate(offset.x,offset.y,offset.z);if(state.hasPose(net.minecraft.world.entity.Pose.SLEEPING)&&state.bedOrientation!=null){float d=state.eyeHeight-.1F;pose.translate(-state.bedOrientation.getStepX()*d,0,-state.bedOrientation.getStepZ()*d);}pose.scale(state.scale,state.scale,state.scale);var access=(HeldFireRendererAccess)renderer;access.primitive$fireRotations(state,pose,state.bodyRot,state.scale);pose.scale(-1,-1,1);access.primitive$fireScale(state,pose);pose.translate(0,-1.501,0);model.setupAnim(state);model.translateToHand(state,arm,pose);pose.rotateDegrees(Axis.XP,-90);pose.rotateDegrees(Axis.YP,180);pose.translate((arm==HumanoidArm.LEFT?-1:1)/16F,2/16F,-10/16F);
        captured=null;sampling=true;try{item.submit(pose,DISCARD,15728880,0,0);}finally{sampling=false;}return captured==null?null:captured.add(mc.player.position());
    }
    public static void initialize(){ClientTickEvents.END_CLIENT_TICK.register(mc->{if(mc.player==null||mc.level==null)return;for(var hand:InteractionHand.values()){var held=mc.player.getItemInHand(hand);long now=LightingClock.now();if(!(Torches.is(held)&&Torches.ignition(held,now)||Lanterns.burning(held,now)||ThrownBottle.isLit(held)))continue;var point=point(mc,hand);if(point==null||!HeldFireWater.wet(mc.level,point))continue;var data=new JsonObject();data.addProperty("hand",hand==InteractionHand.MAIN_HAND?0:1);data.addProperty("x",point.x);data.addProperty("y",point.y);data.addProperty("z",point.z);var request=new JsonObject();request.add("held_fire_water",data);InventoryRecipeBook.request(request);}});}
}
