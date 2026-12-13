package dev.primitivesurvival.client.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Only the two native particle instances created by the apparatus are adjusted. */
@Mixin(Particle.class)
public interface DistillationParticleAccess {
    @Accessor("gravity") void primitive$dripGravity(float value);
    @Invoker("setSize") void primitive$dripSize(float width,float height);
}
