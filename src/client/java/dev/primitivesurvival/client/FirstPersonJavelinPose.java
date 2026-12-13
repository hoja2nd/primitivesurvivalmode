package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

/** One rigid arm/item pose, rotating about a fixed offscreen base rather than the wrist. */
public final class FirstPersonJavelinPose {
    private static final float WINDUP_X=42,WINDUP_Z=42;
    private static final Vector3f RIGHT_BASE=base(HumanoidArm.RIGHT),LEFT_BASE=base(HumanoidArm.LEFT);
    private static final Quaternionfc RIGHT_GRIP=grip(HumanoidArm.RIGHT),LEFT_GRIP=grip(HumanoidArm.LEFT);
    private FirstPersonJavelinPose(){}
    /** A confirmed shot follows through downward, then returns inside the existing 12-tick stroke. */
    public static float followThrough(AtlatlMotion.Pose motion){
        if(!motion.throwing())return 0;
        float down=Mth.clamp((motion.releaseAge()-2)/4,0,1),back=Mth.clamp((motion.releaseAge()-7)/5,0,1);
        return down*down*(3-2*down)*(1-back*back*(3-2*back));
    }
    private static Vector3f base(HumanoidArm arm){
        var pose=new PoseStack();pose.rotateDegrees(Axis.YP,arm==HumanoidArm.RIGHT?-12:12);
        FirstPersonGripArm.orient(pose,arm);
        return pose.last().pose().transformPosition(0,-8F/16,2F/16,new Vector3f());
    }
    public static void wrist(PoseStack pose,Matrix4fc cameraView,float hudFov,float aspect,HumanoidArm arm,AtlatlMotion.Pose motion,float attack,float height){
        float side=arm==HumanoidArm.RIGHT?1:-1;
        float tangent=(float)Math.tan(Math.toRadians(hudFov)*.5),scale=tangent/(float)Math.tan(Math.toRadians(35));
        // The entire skin/sleeve cap fits within this sphere. Its support distance to
        // the bottom frustum plane keeps ALL cap corners outside, at every angle.
        float radius=(float)Math.sqrt(2)*2.25F/16*scale;
        var anchor=new Vector3f(side*.60F*.75F*tangent*aspect,-.75F*tangent-radius*(float)Math.sqrt(1+tangent*tangent)-.01F,-.75F);
        // Move the shared offscreen base down in the active hand camera frame. This
        // lowers skin, sleeve and launcher together and keeps the cut cap hidden.
        anchor.y-=.26F*scale*followThrough(motion);
        // Account for native camera rotation, view lag, walking bob and hurt tilt.
        new Matrix4f(cameraView).mul(pose.last().pose()).invert().transformPosition(anchor);
        pose.translate(anchor.x,anchor.y,anchor.z);
        float swing=Mth.sin(Mth.sqrt(attack)*(float)Math.PI),equip=motion.throwing()?0:height;
        pose.rotateDegrees(Axis.XP,WINDUP_X*motion.windup()-38*motion.stroke()-65*equip-20*swing);
        pose.rotateDegrees(Axis.ZP,side*(WINDUP_Z*motion.windup()-12*motion.stroke()));
        pose.scale(scale,scale,scale);
        var base=arm==HumanoidArm.RIGHT?RIGHT_BASE:LEFT_BASE;
        pose.translate(-base.x,-base.y,-base.z);
        pose.rotateDegrees(Axis.YP,-side*12);
    }
    private static Quaternionfc grip(HumanoidArm arm){
        var skin=new PoseStack();FirstPersonGripArm.orient(skin,arm);
        var forearm=skin.last().pose().getNormalizedRotation(new Quaternionf());
        // Native ItemInHandLayer attachment, followed by the baked third-person
        // display rotation (including ItemTransform's left-hand Y/Z sign fix).
        var third=new Quaternionf().rotationX(-(float)Math.PI/2).rotateY((float)Math.PI)
            .mul(new Quaternionf().rotationXYZ(0,(float)Math.PI/2,(float)Math.toRadians(225)));
        var first=new Quaternionf().rotationXYZ(0,arm==HumanoidArm.RIGHT?(float)Math.PI:0,(float)Math.toRadians(255));
        // Change only the item-to-skin binding. The shared animated wrist and
        // opaque handle point remain untouched throughout draw, throw and return.
        return forearm.mul(third).mul(first.conjugate());
    }
    public static void itemGrip(PoseStack pose,HumanoidArm arm){pose.rotate(arm==HumanoidArm.RIGHT?RIGHT_GRIP:LEFT_GRIP);}
}
