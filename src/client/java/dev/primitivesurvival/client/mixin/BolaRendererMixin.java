package dev.primitivesurvival.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.mounts.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(EntityRenderer.class)
public abstract class BolaRendererMixin {
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void primitive$binding(Entity entity,EntityRenderState state,float delta,CallbackInfo ci){boolean captured=Mounts.supports(entity)&&((MountAccess)entity).primitive$mountPhase()==1;boolean active=BolaBindings.active(entity)&&!captured;((BolaVisualState)state).primitive$bolaBound(active);if(active)net.minecraft.client.Minecraft.getInstance().getTextureManager().getTexture(CapturedBolaLayer.TEXTURE);}
    @Inject(method="submit",at=@At("TAIL"))
    private void primitive$rope(EntityRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci){BolaBindingVisual.submit(state,pose,collector);}
}
