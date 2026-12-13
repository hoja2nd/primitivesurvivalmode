package dev.primitivesurvival.test.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.StoneLampRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(StoneLampRenderer.class)
public abstract class PlacedLampProbeMixin {
    @Inject(method="submit(Ldev/primitivesurvival/client/StoneLampRenderer$State;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("TAIL"))
    private void actualDraw(StoneLampRenderer.State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci){dev.primitivesurvival.test.PlacedLampFlameClientTest.seen(state.lit,state.stone,state.hanging);}
}
