package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.LodgedProjectiles;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class LodgedRenderStateMixin implements LodgedProjectiles.Carrier {
    @Unique private LodgedProjectiles.Frame primitive$frame;

    @Override
    public LodgedProjectiles.Frame primitive$projectiles() {
        return primitive$frame;
    }

    @Override
    public void primitive$projectiles(LodgedProjectiles.Frame frame) {
        primitive$frame = frame;
    }
}
