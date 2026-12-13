package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
/** Reuse the native camera transforms when Iris puts them in the hand projection. */
@Mixin(GameRenderer.class)
public interface PipeCameraBobAccessor {
    @Invoker("bobView") void primitive$walkBob(CameraRenderState camera,PoseStack pose);
    @Invoker("bobHurt") void primitive$hurtBob(CameraRenderState camera,PoseStack pose);
}
