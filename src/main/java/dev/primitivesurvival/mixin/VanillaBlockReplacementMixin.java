package dev.primitivesurvival.mixin;
import dev.primitivesurvival.world.VanillaReplacements;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(LevelChunk.class)
public abstract class VanillaBlockReplacementMixin {
    @ModifyVariable(method="setBlockState",at=@At("HEAD"),argsOnly=true)
    private BlockState primitive$oneBlockVersion(BlockState state){return VanillaReplacements.state(state);}
}
