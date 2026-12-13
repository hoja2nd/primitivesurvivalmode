package dev.primitivesurvival.test.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.test.FirstPersonPassChecks;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonJavelinPose.class)
public abstract class FirstPersonPassCaptureMixin {
    @Inject(method="wrist",at=@At("RETURN"))
    private static void primitive$captureActualHandPass(PoseStack pose,Matrix4fc supplied,float fov,float aspect,HumanoidArm arm,AtlatlMotion.Pose motion,float attack,float height,CallbackInfo ci){
        FirstPersonPassChecks.capture(pose,fov,aspect,arm,motion);
    }
}
