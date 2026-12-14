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
        if(!owned) return original.call(pos);
        var witnesses=PiglinMarket.witnesses(level,player,pos);
        boolean broken=original.call(pos);
        if (broken && !DimensionStructures.owned(level.getChunkAt(pos),pos))
            for(var pig:witnesses) PiglinMarket.angerWitness(pig,player);
        return broken;
    }
}
