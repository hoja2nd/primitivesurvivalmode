package dev.primitivesurvival.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.primitivesurvival.world.QuartzGeodes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(GeodeFeature.class)
public abstract class QuartzGeodeMixin {
    @WrapMethod(method="place")
    private boolean primitive$crystals(WorldGenLevel level,ChunkGenerator generator,RandomSource random,BlockPos origin,Operation<Boolean> original){
        var feature=(GeodeFeature)(Object)this;
        return QuartzGeodes.amethyst(feature)&&QuartzGeodes.quartzAt(level.getSeed(),origin)?QuartzGeodes.quartz(feature).place(level,generator,random,origin):original.call(level,generator,random,origin);
    }
}
