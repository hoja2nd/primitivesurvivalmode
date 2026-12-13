package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.Wildlife;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Mob.class)
public abstract class BearMeleeRangeMixin {
    @ModifyVariable(method="getAttackBoundingBox", at=@At("HEAD"), argsOnly=true)
    private double primitive$scaleBearReach(double padding) {
        var mob = (Mob)(Object)this;
        if (mob.getType() == EntityTypes.POLAR_BEAR || mob.getType() == Wildlife.TYPES.get("bear")) {
            return padding * mob.getScale();
        }
        return padding;
    }
}
