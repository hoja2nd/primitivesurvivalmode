package dev.primitivesurvival.test.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.FirstPersonJavelinPose;
import dev.primitivesurvival.test.Grip2711ClientTest;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(FirstPersonJavelinPose.class)
public abstract class JavelinGrip2711ProbeMixin {
    @Inject(method="itemGrip",at=@At("RETURN"))
    private static void primitive$actualItemAngle(PoseStack pose,HumanoidArm arm,CallbackInfo ci){Grip2711ClientTest.capture(pose,arm);}
}
