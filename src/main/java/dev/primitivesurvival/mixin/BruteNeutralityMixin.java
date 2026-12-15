package dev.primitivesurvival.mixin;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(PiglinBruteAi.class)
public abstract class BruteNeutralityMixin {
    @Inject(method="findNearestValidAttackTarget",at=@At("RETURN"),cancellable=true)
    private static void primitive$respectGold(ServerLevel level,AbstractPiglin pig,CallbackInfoReturnable<Optional<? extends LivingEntity>> cir) {
        if (cir.getReturnValue().orElse(null) instanceof Player player && PiglinAi.isWearingSafeArmor(player)
            && !pig.getBrain().getMemory(MemoryModuleType.ANGRY_AT).filter(player.getUUID()::equals).isPresent()) {
            cir.setReturnValue(pig.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
                .flatMap(visible->visible.findClosest(e -> e instanceof Player p && !p.isCreative() && !p.isSpectator()
                    && !PiglinAi.isWearingSafeArmor(p) && pig.canAttack(p))));
        }
        if(cir.getReturnValue().isEmpty())
            cir.setReturnValue(dev.primitivesurvival.dimensions.PiglinMarket.unarmoredTribesperson(pig));
    }
}
