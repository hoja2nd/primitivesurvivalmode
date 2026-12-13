package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.mounts.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractHorseRenderer.class)
public abstract class MountRendererMixin extends LivingEntityRenderer<AbstractHorse,EquineRenderState,EntityModel<EquineRenderState>> {
    protected MountRendererMixin(EntityRendererProvider.Context c,EntityModel<EquineRenderState> m,float shadow){super(c,m,shadow);}
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$bindings(CallbackInfo ci){addLayer(new CapturedBolaLayer(this));addLayer(new SaddleBagLayer(this));addLayer(new RopeBridleLayer(this));}
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/animal/equine/AbstractHorse;Lnet/minecraft/client/renderer/entity/state/EquineRenderState;F)V",at=@At("TAIL"))
    private void primitive$captureVisual(AbstractHorse horse,EquineRenderState state,float delta,CallbackInfo ci){
        ((MountVisualState)state).primitive$slowWalkHead(Mounts.riddenWalk(horse));
        int phase=Mounts.supports(horse)?((MountAccess)horse).primitive$mountPhase():0;((MountVisualState)state).primitive$capturePhase(phase);
        ((MountVisualState)state).primitive$saddleBags(Mounts.supports(horse));
        ((MountVisualState)state).primitive$ropeBridle(Mounts.supports(horse)&&((MountAccess)horse).primitive$hasReins());
        ((MountVisualState)state).primitive$ropeModel(horse.getType()==net.minecraft.world.entity.EntityTypes.DONKEY?1:horse.getType()==net.minecraft.world.entity.EntityTypes.MULE?2:0);
        if(Mounts.supports(horse)&&horse.isSaddled())net.minecraft.client.Minecraft.getInstance().getTextureManager().getTexture(SaddleBagLayer.TEXTURE);
        if(phase==1)net.minecraft.client.Minecraft.getInstance().getTextureManager().getTexture(CapturedBolaLayer.TEXTURE);
    }
}
