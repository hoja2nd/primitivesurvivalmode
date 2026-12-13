package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(LivingEntityRenderer.class)
public interface HeldFireRendererAccess {
    @Invoker("setupRotations") void primitive$fireRotations(LivingEntityRenderState state,PoseStack pose,float bodyRot,float scale);
    @Invoker("scale") void primitive$fireScale(LivingEntityRenderState state,PoseStack pose);
}
