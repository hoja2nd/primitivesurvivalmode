package dev.primitivesurvival.client.mixin;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.model.animal.wolf.WolfModel;
import dev.primitivesurvival.client.WolfEyesLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Appearance only: never manufacture gameplay anger against an owner. */
@Mixin(WolfRenderer.class)
public abstract class NativeWolfPoseMixin extends AgeableMobRenderer<Wolf,WolfRenderState,WolfModel> {
    protected NativeWolfPoseMixin(EntityRendererProvider.Context c,WolfModel adult,WolfModel baby,float shadow){super(c,adult,baby,shadow);}
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$eyes(CallbackInfo ci){addLayer(new WolfEyesLayer(this));}
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/animal/wolf/Wolf;Lnet/minecraft/client/renderer/entity/state/WolfRenderState;F)V",at=@At("TAIL"))
    private void primitive$alertPose(Wolf wolf,WolfRenderState state,float tick,CallbackInfo ci){state.isAngry=true;state.tailAngle=1.5393804F;net.minecraft.client.Minecraft.getInstance().getTextureManager().getTexture(state.isBaby?WolfEyesLayer.BABY:WolfEyesLayer.ADULT);}
}
