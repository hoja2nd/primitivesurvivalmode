package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.BolaVisualState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.*;
@Mixin(EntityRenderState.class)
public abstract class BolaStateMixin implements BolaVisualState {
    @Unique private boolean primitive$bound;
    public boolean primitive$bolaBound(){return primitive$bound;}
    public void primitive$bolaBound(boolean value){primitive$bound=value;}
}
