package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.AnimalSight;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.sensing.Sensing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Keep the native per-tick sensing cache and native melee timing/damage. */
@Mixin(Sensing.class)
public abstract class AnimalSensingMixin {
    @Redirect(method="hasLineOfSight",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Mob;hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean primitive$foliageSight(Mob observer,Entity target){return AnimalSight.canSee(observer,target);}
}
