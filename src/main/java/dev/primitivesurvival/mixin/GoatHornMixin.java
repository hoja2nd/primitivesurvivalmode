package dev.primitivesurvival.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Goat.class)
public abstract class GoatHornMixin {
    @Redirect(method = "dropHorn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean primitive$skipShedHornItem(Level level, Entity horn) {
        // Native impact still removes the visible horn, while the new crafting material comes from mouflon.
        return false;
    }
}
