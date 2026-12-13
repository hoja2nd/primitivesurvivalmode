package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.fire.BeltLanterns;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AvatarRenderer.class)
public abstract class BeltLanternAvatarMixin extends LivingEntityRenderer<Avatar,AvatarRenderState,PlayerModel> {
    protected BeltLanternAvatarMixin(EntityRendererProvider.Context c,PlayerModel m,float shadow){super(c,m,shadow);}
    @Inject(method="<init>",at=@At("TAIL"))private void primitive$beltLayer(EntityRendererProvider.Context c,boolean slim,CallbackInfo ci){addLayer(new BeltLanternLayer((RenderLayerParent<AvatarRenderState,PlayerModel>)(Object)this));}
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void primitive$beltState(Avatar entity,AvatarRenderState state,float delta,CallbackInfo ci){var visual=(BeltLanternVisualState)state;boolean lit=entity instanceof Player p&&!BeltLanterns.display(p).isEmpty();visual.primitive$beltLit(lit);if(lit){var angles=BeltLanternMotion.sample(entity.getUUID(),delta);visual.primitive$beltAngles(angles[0],angles[1]);}}
}
