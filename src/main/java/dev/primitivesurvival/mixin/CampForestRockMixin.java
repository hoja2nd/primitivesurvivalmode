package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.CampClearings;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.BlockBlobFeature;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(BlockBlobFeature.class)
public abstract class CampForestRockMixin {
    @Shadow public abstract BlockState state();
    @Inject(method="place",at=@At("HEAD"),cancellable=true)
    private void primitive$clearVillageRock(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin,CallbackInfoReturnable<Boolean> cir){if(state().is(Blocks.MOSSY_COBBLESTONE)&&CampClearings.blocked(world,origin,4))cir.setReturnValue(false);}
}
