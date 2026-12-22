package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CreateWorldScreen.class)
public abstract class InitialProfileMixin {
    @ModifyExpressionValue(method="onCreate",at=@At(value="NEW",target="net/minecraft/world/level/storage/PrimaryLevelData"))
    private PrimaryLevelData primitive$select(PrimaryLevelData data){
        PrimitiveDifficulty.lockNew(data,PrimitiveDifficultyClient.initial(((CreateWorldScreen)(Object)this).getUiState()));
        return data;
    }
}
