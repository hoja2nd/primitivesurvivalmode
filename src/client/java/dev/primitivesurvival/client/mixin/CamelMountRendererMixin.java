package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.mounts.Mounts;
import net.minecraft.client.model.animal.camel.CamelModel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import net.minecraft.world.entity.animal.camel.Camel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CamelRenderer.class)
public abstract class CamelMountRendererMixin extends LivingEntityRenderer<Camel,CamelRenderState,CamelModel> {
    protected CamelMountRendererMixin(EntityRendererProvider.Context c,CamelModel m,float shadow){super(c,m,shadow);}
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$bags(CallbackInfo ci){addLayer(new CamelSaddleBagLayer(this));addLayer(new CamelRopeBridleLayer(this));}
    @Inject(method="extractAdditionalState",at=@At("TAIL"))
    private static void primitive$state(Camel camel,CamelRenderState state,float delta,CallbackInfo ci){((MountVisualState)state).primitive$saddleBags(Mounts.supports(camel));((MountVisualState)state).primitive$ropeBridle(Mounts.supports(camel)&&((dev.primitivesurvival.mounts.MountAccess)camel).primitive$hasReins());}
}
