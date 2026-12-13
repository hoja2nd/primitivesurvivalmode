package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.CalmLivestock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.AnimalPanic;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnimalPanic.class)
public abstract class LivestockBrainPanicMixin {
    private static boolean calm(PathfinderMob mob){
        if(!CalmLivestock.applies(mob))return false;
        if(mob.getBrain().hasMemoryValue(MemoryModuleType.IS_PANICKING)){
            mob.getBrain().eraseMemory(MemoryModuleType.IS_PANICKING);mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);mob.getBrain().eraseMemory(MemoryModuleType.PATH);mob.getNavigation().stop();mob.getMoveControl().setWait();
        }
        return true;
    }
    @Inject(method="checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PathfinderMob;)Z",at=@At("HEAD"),cancellable=true)
    private void primitive$noStart(ServerLevel w,PathfinderMob mob,CallbackInfoReturnable<Boolean> ci){if(calm(mob))ci.setReturnValue(false);}
    @Inject(method="canStillUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PathfinderMob;J)Z",at=@At("HEAD"),cancellable=true)
    private void primitive$noContinue(ServerLevel w,PathfinderMob mob,long tick,CallbackInfoReturnable<Boolean> ci){if(calm(mob))ci.setReturnValue(false);}
}
