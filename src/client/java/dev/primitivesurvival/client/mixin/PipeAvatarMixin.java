package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.tobacco.Tobacco;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AvatarRenderer.class)
public abstract class PipeAvatarMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void primitive$pipeState(Avatar entity,AvatarRenderState state,float delta,CallbackInfo ci){for(var arm:HumanoidArm.values()){var held=arm==HumanoidArm.RIGHT?state.rightHandItemStack:state.leftHandItemStack;((PipeVisualState)state).primitive$pipe(arm,Tobacco.is(held),entity instanceof Player p?PipeMotion.progress(p,arm,delta):0);}}
}
