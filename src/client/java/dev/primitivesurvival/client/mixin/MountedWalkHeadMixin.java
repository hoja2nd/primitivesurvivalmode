package dev.primitivesurvival.client.mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.client.MountVisualState;
import net.minecraft.client.model.animal.equine.AbstractEquineModel;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** Only the first cosine is the head nod; the native leg/tail/standing phases remain untouched. */
@Mixin(AbstractEquineModel.class)
public abstract class MountedWalkHeadMixin {
    @ModifyExpressionValue(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/EquineRenderState;)V",at=@At(value="INVOKE",target="Lnet/minecraft/util/Mth;cos(D)F",ordinal=0))
    private float slowNod(float nativeValue,EquineRenderState state){return state.isRidden&&((MountVisualState)state).primitive$slowWalkHead()?Mth.cos(state.walkAnimationPos*.4F):nativeValue;}
}
