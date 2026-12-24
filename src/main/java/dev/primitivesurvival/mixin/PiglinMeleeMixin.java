package dev.primitivesurvival.mixin;

import dev.primitivesurvival.combat.PiglinMelee;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.monster.piglin.PiglinBruteAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({PiglinAi.class, PiglinBruteAi.class})
public abstract class PiglinMeleeMixin {
    @Redirect(method="initFightActivity", at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/ai/behavior/MeleeAttack;create(I)Lnet/minecraft/world/entity/ai/behavior/OneShot;"))
    private static OneShot<?> primitive$weaponCadence(int ignored) {
        return new PiglinMelee();
    }
}
