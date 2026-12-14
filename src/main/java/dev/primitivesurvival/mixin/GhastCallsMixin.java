package dev.primitivesurvival.mixin;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Ghast.class)
public abstract class GhastCallsMixin extends Mob {
    protected GhastCallsMixin(EntityType<? extends Mob> type, Level level) { super(type,level); }

    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$stagger(EntityType<? extends Ghast> type, Level level, CallbackInfo ci) {
        ambientSoundTime = -getAmbientSoundInterval();
    }

    // Mob uses this cooldown only for idle sounds. Leave attack and hurt sounds alone.
    @Override public int getAmbientSoundInterval() {
        return 400 + getRandom().nextInt(201);
    }
}
