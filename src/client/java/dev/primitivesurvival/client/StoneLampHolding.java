package dev.primitivesurvival.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.fire.Lanterns;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
/** One shared palm anchor for the native skin and the small stone bowl. */
public final class StoneLampHolding {
    public static boolean is(ItemStack stack){return Lanterns.STONE_ITEM!=null&&stack.is(Lanterns.STONE_ITEM);}
    public static void palm(PoseStack pose,Matrix4fc activeView,float hudFov,float aspect,HumanoidArm arm,float attack,float height){
        float sign=arm==HumanoidArm.RIGHT?1:-1;float scale=(float)(Math.tan(Math.toRadians(hudFov)*.5)/Math.tan(Math.toRadians(35)));
        pose.setIdentity();pose.mulPose(new Matrix4f(activeView).invert());
        pose.translate(sign*.48F*scale*aspect/(16F/9),(-.34F-height*.25F)*scale,-.75F);
        pose.rotateDegrees(Axis.XP,-12*(float)Math.sin(Math.sqrt(attack)*Math.PI));pose.scale(scale,scale,scale);
    }
    public static void skin(PoseStack pose){pose.rotateDegrees(Axis.XP,-60);pose.rotateDegrees(Axis.YP,180);}
}
