package dev.primitivesurvival.test;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Observe the real hand pass, independently of the matrix supplied to the pose helper. */
public final class FirstPersonPassChecks {
    public static volatile boolean enabled;
    public static volatile long frames;
    public static volatile Frame latest;
    public record Frame(Matrix4f view,Matrix4f wrist,float fov,float aspect,HumanoidArm arm,AtlatlMotion.Pose motion,boolean slim){}
    public static void capture(PoseStack pose,float fov,float aspect,HumanoidArm arm,AtlatlMotion.Pose motion){
        if(!enabled)return;
        var avatar=Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.playerRenderState.avatarRenderState;
        latest=new Frame(new Matrix4f(RenderSystem.getModelViewStack()),new Matrix4f(pose.last().pose()),fov,aspect,arm,motion,avatar.skin.model()==net.minecraft.world.entity.player.PlayerModelType.SLIM);frames++;
    }
    private static void check(boolean yes,String text){if(!yes)throw new AssertionError(text);}
    public static void verify(HumanoidArm side,long after){
        verify(side,after,false);
    }
    public static void verify(HumanoidArm side,long after,boolean lowered){
        check(frames>after&&latest!=null&&latest.arm()==side,"The real rendered javelin hand was captured");
        var f=latest;var item=new Matrix4f(f.view()).mul(f.wrist());
        var projection=new Matrix4f().perspective((float)Math.toRadians(f.fov()),f.aspect(),.05F,100);
        var wrist=item.transformPosition(0,0,0,new Vector3f());var screen=projection.transformProject(new Vector3f(wrist));
        check(wrist.z()<-.05F&&Math.abs(screen.x)<1&&screen.y<1&&(lowered?screen.y>-3:screen.y>-1),"Actual hand/item wrist follows the intended visible/downward frame: "+screen);
        var local=new PoseStack();FirstPersonGripArm.orient(local,side);var model=FirstPersonGripArm.get(f.slim(),side);model.alignWrist(local);
        var skin=new Matrix4f(item).mul(local.last().pose());float grip=(side==HumanoidArm.RIGHT?-1:1)*(f.slim()?.5F:1)/16;
        check(skin.transformPosition(grip,8F/16,-2F/16,new Vector3f()).distance(wrist)<2e-6,"Actual skin and item meet at one wrist");
        for(var part:java.util.List.of(model.root(),model.root().getChild("sleeve")))for(var cube:((ArmPartAccessor)(Object)part).primitive$cubes())for(var face:cube.polygons)for(var vertex:face.vertices())if(vertex.y()==0){
            var cap=skin.transformPosition(vertex.x()/16,0,vertex.z()/16,new Vector3f());
            check(cap.z()<-.05F&&projection.transformProject(cap).y<-1,"The real skin/sleeve cut stays outside the screen instead of floating in the sky");
        }
    }
}
