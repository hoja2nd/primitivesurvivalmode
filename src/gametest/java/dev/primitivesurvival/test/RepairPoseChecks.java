package dev.primitivesurvival.test;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.*;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import org.joml.Vector3f;

final class RepairPoseChecks {
    private static Object field(Object o,String n){try{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static ItemTransform transform(net.minecraft.client.Minecraft mc,ItemStack stack,ItemDisplayContext context){var item=new ItemStackRenderState();new ItemModelResolver(mc.getModelManager()).updateForLiving(item,stack,context,mc.player);return (ItemTransform)field(((Object[])field(item,"layers"))[0],"itemTransform");}
    static void bow(ClientGameTestContext c,InteractionHand hand){c.runOnClient(mc->{var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=(net.minecraft.client.renderer.entity.state.AvatarRenderState)renderer.createRenderState(mc.player,0);var arm=hand.asArm(state.mainArm);boolean left=arm==HumanoidArm.LEFT;var stack=mc.player.getItemInHand(hand);var model=new PlayerModel(PlayerModel.createMesh(CubeDeformation.NONE,false).getRoot().bake(64,64),false);model.setupAnim(state);var p=new PoseStack();p.rotateDegrees(Axis.YP,180-state.bodyRot);p.scale(-1,-1,1);model.translateToHand(state,arm,p);p.rotateDegrees(Axis.XP,-90);p.rotateDegrees(Axis.YP,180);p.translate((left?-1:1)/16F,2F/16,-10F/16);transform(mc,stack,left?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).apply(left,p.last());var arrow=p.last().pose().transformDirection(1,0,0,new Vector3f()).normalize();var up=p.last().pose().transformDirection(0,1,0,new Vector3f()).normalize();var look=mc.player.getViewVector(0);if(arrow.dot(new Vector3f((float)look.x,(float)look.y,(float)look.z))<.98||up.y<.9)throw new AssertionError("Third-person bow must aim forward with upright limbs: "+arrow+" "+up);
        var first=new PoseStack();int sign=left?-1:1;first.rotateDegrees(Axis.XP,-13.935F);first.rotateDegrees(Axis.YP,sign*35.3F);first.rotateDegrees(Axis.ZP,sign*-9.785F);first.scale(1,1,1.2F);first.rotateDegrees(Axis.YN,sign*45F);transform(mc,stack,left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).apply(left,first.last());arrow=first.last().pose().transformDirection(1,0,0,new Vector3f()).normalize();if(arrow.z>-.85)throw new AssertionError("First-person arrow points away from the camera: "+arrow);
    });}
    static void torch(ClientGameTestContext c,InteractionHand hand){c.runOnClient(mc->{boolean left=hand.asArm(mc.player.getMainArm())==HumanoidArm.LEFT;var pose=new PoseStack();transform(mc,mc.player.getItemInHand(hand),left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).apply(left,pose.last());var burning=pose.last().pose().transformDirection(1,1,0,new Vector3f()).normalize();if(burning.y<.999)throw new AssertionError("The actual first-person burning end must point up in either hand: "+burning);});}
}
