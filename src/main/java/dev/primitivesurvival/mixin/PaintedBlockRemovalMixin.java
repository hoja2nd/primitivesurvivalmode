package dev.primitivesurvival.mixin;
import dev.primitivesurvival.painting.Painting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LevelChunk.class)
public abstract class PaintedBlockRemovalMixin {
    @Inject(method="setBlockState",at=@At("RETURN"))
    private void primitive$removePaint(BlockPos pos,BlockState state,int flags,CallbackInfoReturnable<BlockState> callback){var old=callback.getReturnValue();if(old!=null&&old.getBlock()!=state.getBlock())Painting.remove((LevelChunk)(Object)this,pos);}
}
