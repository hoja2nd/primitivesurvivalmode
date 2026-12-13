package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Project the actual submitted native arm meshes, not just the pose's nominal origin. */
final class FirstPersonAnchorChecks {
    private static void check(boolean value,String text){if(!value)throw new AssertionError(text);}
    static void verify(){
        var phases=new ArrayList<AtlatlMotion.Pose>();
        for(int i=0;i<=20;i++)phases.add(new AtlatlMotion.Pose(true,i/20F,0,-1));
        for(int i=0;i<=24;i++){
            float age=i/2F,t=Math.clamp(age/4,0,1),forward=t*t*(3-2*t),r=Math.clamp((age-5)/7,0,1);
            phases.add(new AtlatlMotion.Pose(true,1-forward,forward*(1-r*r*(3-2*r)),age));
        }
        int samples=0,capVertices=0;
        for(boolean slim:new boolean[]{false,true})for(var side:HumanoidArm.values())for(float fov:new float[]{40,60,70,100})for(float aspect:new float[]{4F/3,16F/10,16F/9,21F/9}){
            var model=FirstPersonGripArm.get(slim,side);
            float x=(side==HumanoidArm.RIGHT?-1:1)*(slim?.5F:1)/16;
            var projection=new Matrix4f().perspective((float)Math.toRadians(fov),aspect,.05F,100);
            Vector3f fixedBase=null;
            Matrix4f relative=null;
            for(var phase:phases)for(int bob=0;bob<2;bob++){
                var view=new Matrix4f().rotateX(.37F).rotateY(1.2F);
                var wrist=new PoseStack();wrist.mulPose(view.invert(new Matrix4f()));
                // Native walking/hurt/view-lag changes must not dislodge the lower end.
                wrist.mulPose(new Matrix4f().translate(.03F*bob,-.025F*bob,0).rotateZ(.07F*bob).rotateX(.04F*bob));
                FirstPersonJavelinPose.wrist(wrist,view,fov,aspect,side,phase,0,0);
                var itemMatrix=new Matrix4f(view).mul(wrist.last().pose());
                FirstPersonGripArm.orient(wrist,side);model.alignWrist(wrist);
                var armMatrix=new Matrix4f(view).mul(wrist.last().pose());
                var joint=armMatrix.transformPosition(x,8F/16,-2F/16,new Vector3f());
                check(joint.distance(itemMatrix.transformPosition(0,0,0,new Vector3f()))<2e-6,"Arm skin and loaded/empty item meet at the same real wrist in every animation frame");
                var relation=itemMatrix.invert(new Matrix4f()).mul(armMatrix);
                if(relative==null)relative=relation;
                check(relative.equals(relation,3e-6F),"Arm and javelin keep a constant relative angle and position through charge/release; no arm-only windup");
                var base=armMatrix.transformPosition(x,0,0,new Vector3f());
                var projectedBase=projection.transformProject(new Vector3f(base));
                if(fixedBase==null)fixedBase=projectedBase;
                check(Math.abs(projectedBase.x-fixedBase.x)<3e-6&&Math.abs(projectedBase.z-fixedBase.z)<3e-6&&projectedBase.y<=fixedBase.y+3e-6&&(phase.throwing()||Math.abs(projectedBase.y-fixedBase.y)<3e-6),"The base permits only confirmed downward follow-through and stays stable under native bob/camera rotations");
                for(var part:List.of(model.root(),model.root().getChild("sleeve")))for(var cube:((ArmPartAccessor)(Object)part).primitive$cubes())for(var face:cube.polygons)for(var vertex:face.vertices())if(vertex.y()==0){
                    var cap=armMatrix.transformPosition(vertex.x()/16,vertex.y()/16,vertex.z()/16,new Vector3f());
                    check(cap.z()<-.05F&&projection.transformProject(cap).y<-1,"Every native skin/sleeve cut-cap corner stays below the actual viewport, including slim/wide and both hands");
                    capVertices++;
                }
                samples++;
            }
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_FIRST_PERSON_ANCHOR samples={} capVertices={} sharedRigidPose=true wristConnected=true stableScreenBaseWithDownwardFollowThrough=true hiddenSkinAndSleeveCaps=true hudFov=40,60,70,100 aspects=4:3,16:10,16:9,21:9 wideAndSlim=true bothHands=true nativeBobAndCamera=true",samples,capVertices);
    }
}
