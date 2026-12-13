package dev.primitivesurvival.carcass;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The incoming ray relative to the target's position and facing when struck. */
public record ProjectileImpact(Vec3 point, Vec3 direction, boolean alreadyCarcass) {
    public static ProjectileImpact capture(LivingEntity target, Vec3 hit, Vec3 velocity) {
        float yaw = bodyYaw(target) * ((float) Math.PI / 180);
        return new ProjectileImpact(hit.subtract(target.position()).yRot(yaw),
            velocity.normalize().yRot(yaw), target instanceof CarcassEntity);
    }

    public static float bodyYaw(LivingEntity target) {
        return target instanceof CarcassEntity ? target.getYRot() : target.yBodyRot;
    }
}
