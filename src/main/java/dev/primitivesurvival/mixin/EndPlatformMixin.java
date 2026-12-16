package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.world.Geology;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EndPlatformFeature.class)
public abstract class EndPlatformMixin {
    // The native repair check must recognize both obsidians before it destroys an intact floor.
    @ModifyExpressionValue(method="createEndPlatform",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/ServerLevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState primitive$platformMaterial(BlockState current) {
        return current.getBlock()==Geology.ROCKS.get("obsidian") ? Blocks.OBSIDIAN.defaultBlockState() : current;
    }
}
