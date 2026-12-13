package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.test.Gallop2810Probe;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PathNavigation.class)
public abstract class Gallop2810PathProbeMixin {
    @Shadow @Final protected Mob mob;
    @Inject(method="createPath",at=@At("HEAD"))
    private void primitive$countMountedPathSearches(CallbackInfoReturnable<Path> ci){if(mob==Gallop2810Probe.monitored)Gallop2810Probe.pathSearches++;}
}
