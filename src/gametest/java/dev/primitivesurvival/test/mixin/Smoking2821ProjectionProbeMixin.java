package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.test.Smoking2821ScreenChecks;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(ProjectionMatrixBuffer.class)
public abstract class Smoking2821ProjectionProbeMixin {
    @Unique private boolean primitive$hand;
    @Inject(method="<init>",at=@At("RETURN")) private void name(String name,CallbackInfo ci){primitive$hand=name.equals("3d hud")||name.equals("hand (Iris)");}
    @Inject(method="writeBuffer",at=@At("HEAD")) private void uploaded(Matrix4f matrix,CallbackInfoReturnable<GpuBufferSlice> ci){if(primitive$hand)Smoking2821ScreenChecks.projection=new Matrix4f(matrix);}
}
