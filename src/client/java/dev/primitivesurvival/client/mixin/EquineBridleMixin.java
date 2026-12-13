package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.RopeBridleLayer;
import net.minecraft.client.model.animal.equine.EquineSaddleModel;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(EquineSaddleModel.class)
public abstract class EquineBridleMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/EquineRenderState;)V",at=@At("TAIL"))
    private void primitive$ropeHead(EquineRenderState state,CallbackInfo ci){RopeBridleLayer.nativeBridle((EquineSaddleModel)(Object)this,state);}
}
