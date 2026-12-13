package dev.primitivesurvival.carcass;

import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;

public interface CarcassProjectile {
    void primitive$embed(LivingEntity target, ProjectileImpact impact);

    UUID primitive$lodgedTarget();

    ProjectileImpact primitive$impact();
}
