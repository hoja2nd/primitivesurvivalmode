package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.CamelRopeBridleLayer;
import net.minecraft.client.model.animal.camel.CamelSaddleModel;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(CamelSaddleModel.class)
public abstract class CamelBridleMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/CamelRenderState;)V",at=@At("TAIL"))
    private void primitive$ropeHead(CamelRenderState state,CallbackInfo ci){CamelRopeBridleLayer.nativeBridle((CamelSaddleModel)(Object)this,state);}
}
