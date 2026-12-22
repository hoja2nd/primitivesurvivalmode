package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.server.Main;
import net.minecraft.server.dedicated.DedicatedServerSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Main.class)
public abstract class DedicatedProfileMixin {
    @ModifyExpressionValue(method="createNewWorldData",at=@At(value="NEW",target="net/minecraft/world/level/storage/PrimaryLevelData"))
    private static PrimaryLevelData primitive$select(PrimaryLevelData data,DedicatedServerSettings settings){
        PrimitiveDifficulty.lockNew(data,((PrimitiveDifficulty.InitialChoice)settings.getProperties()).primitive$initial());
        return data;
    }
}
