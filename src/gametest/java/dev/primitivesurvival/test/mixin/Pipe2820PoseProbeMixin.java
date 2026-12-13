package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.client.PipeMotion;
import dev.primitivesurvival.test.Pipe2820PoseChecks;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PipeMotion.class)
public abstract class Pipe2820PoseProbeMixin {
    @Inject(method="anchor",at=@At("HEAD")) private static void before(PoseStack pose,Matrix4fc view,Vector3f target,boolean steady,CallbackInfo ci){Pipe2820PoseChecks.before(view,pose.last().pose(),steady);}
    @Inject(method="anchor",at=@At("TAIL")) private static void after(PoseStack pose,Matrix4fc view,Vector3f target,boolean steady,CallbackInfo ci){Pipe2820PoseChecks.after(view,pose.last().pose(),steady);}
}
