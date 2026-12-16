package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.CitadelSite;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LavaFluid.class)
public abstract class CitadelLavaMixin {
    @Inject(method="spreadTo",at=@At("HEAD"),cancellable=true)
    private void primitive$stopFalls(LevelAccessor level,BlockPos pos,BlockState target,Direction direction,
            FluidState fluid,CallbackInfo ci) {
        if(dev.primitivesurvival.dimensions.FortressLava.preview(pos)
                || level instanceof ServerLevel server && CitadelSite.incoming(server,pos,direction))ci.cancel();
    }
}
