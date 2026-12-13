package dev.primitivesurvival.client.mixin;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(WorldOptionsScreen.class)
public interface DifficultyOptionsAccess {
    @Invoker("updateApplyChangesActiveState") void primitive$updateApplyState();
}
