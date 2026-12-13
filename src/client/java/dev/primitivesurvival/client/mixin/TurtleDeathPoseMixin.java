package dev.primitivesurvival.client.mixin;
import net.minecraft.client.renderer.entity.TurtleRenderer;
import net.minecraft.client.renderer.entity.state.TurtleRenderState;
import net.minecraft.world.entity.animal.turtle.Turtle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the native dying turtle upright until the persistent carcass takes its place. */
@Mixin(TurtleRenderer.class)
public abstract class TurtleDeathPoseMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/animal/turtle/Turtle;Lnet/minecraft/client/renderer/entity/state/TurtleRenderState;F)V",at=@At("TAIL"))
    private void primitive$upright(Turtle entity,TurtleRenderState state,float partial,CallbackInfo ci){if(entity.isDeadOrDying())state.deathTime=0;}
}
