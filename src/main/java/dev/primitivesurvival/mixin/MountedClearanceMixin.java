package dev.primitivesurvival.mixin;

import dev.primitivesurvival.world.MountedClearance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(Entity.class)
public abstract class MountedClearanceMixin {
    @ModifyReturnValue(method="collide",at=@At("RETURN"))
    private Vec3 primitive$riderClearance(Vec3 movement){
        return MountedClearance.clip((Entity)(Object)this,movement);
    }
}
