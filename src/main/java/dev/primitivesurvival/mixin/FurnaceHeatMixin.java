package dev.primitivesurvival.mixin;

import dev.primitivesurvival.furnace.NetherHeat;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractFurnaceBlock.class)
public abstract class FurnaceHeatMixin {
    @Inject(method="createBlockStateDefinition",at=@At("TAIL"))
    private void primitive$heatProperty(StateDefinition.Builder<Block,BlockState> builder,CallbackInfo ci) {
        if((Object)this instanceof FurnaceBlock)builder.add(NetherHeat.SOUL);
    }

    @ModifyArg(method="<init>",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/AbstractFurnaceBlock;registerDefaultState(Lnet/minecraft/world/level/block/state/BlockState;)V"),index=0)
    private BlockState primitive$cold(BlockState state) {
        return state.hasProperty(NetherHeat.SOUL) ? state.setValue(NetherHeat.SOUL,false) : state;
    }
}
