package dev.primitivesurvival.mixin;
import dev.primitivesurvival.world.VanillaReplacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(Level.class)
public abstract class VanillaLevelReplacementMixin {
    @ModifyVariable(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("HEAD"),argsOnly=true)
    private BlockState primitive$replacementBeforeUpdates(BlockState state){return VanillaReplacements.state(state);}
}
