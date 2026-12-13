package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.CampClearings;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin({TreeFeature.class,FallenTreeFeature.class})
public abstract class CampTreeFeatureMixin {
    @Inject(method="place",at=@At("HEAD"),cancellable=true)
    private void primitive$clearVillageCanopy(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin,CallbackInfoReturnable<Boolean> cir){
        int reach=(Object)this instanceof FallenTreeFeature f?Math.max(1,f.logLength().maxInclusive()+1):16;
        if(CampClearings.blocked(world,origin,reach))cir.setReturnValue(false);
    }
}
