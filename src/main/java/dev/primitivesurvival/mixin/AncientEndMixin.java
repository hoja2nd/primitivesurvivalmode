package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class AncientEndMixin {
    @ModifyExpressionValue(method="<init>",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/dimension/DimensionType;hasEnderDragonFight()Z"))
    private boolean primitive$noFight(boolean original) {
        return original && ((ServerLevel)(Object)this).dimension()!=Level.END;
    }
}
