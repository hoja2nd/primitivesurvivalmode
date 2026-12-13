package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.primitivesurvival.dimensions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;

@Mixin(ServerPlayerGameMode.class)
public abstract class PiglinProtectionMixin {
    @Shadow protected ServerLevel level;
    @Shadow @Final protected ServerPlayer player;
    @WrapMethod(method="destroyBlock")
    private boolean primitive$protect(BlockPos pos,Operation<Boolean> original) {
        boolean owned=level.dimension()==Level.NETHER && DimensionStructures.owned(level.getChunkAt(pos),pos);
        boolean broken=original.call(pos);
        if (broken && owned) PiglinMarket.anger(level,player,player.getBoundingBox(),false);
        return broken;
    }
}
