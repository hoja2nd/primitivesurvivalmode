package dev.primitivesurvival.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpreadingSnowyBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keep native light/water/snow/decay checks; gate only a successful dirt-to-grass conversion. */
@Mixin(SpreadingSnowyBlock.class)
public abstract class GrassSpreadMixin {
    @Unique private static final TagKey<Block> primitive$soilProtectingCrops=TagKey.create(Registries.BLOCK,Identifier.parse("primitive_survival:protects_soil_from_grass"));

    @Redirect(method="randomTick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean primitive$protectCropsAndSlowSpread(ServerLevel world,BlockPos target,BlockState result,BlockState source,ServerLevel level,BlockPos origin,RandomSource random){
        if(result.is(Blocks.GRASS_BLOCK)&&world.getBlockState(target).is(Blocks.DIRT)){
            if(world.getBlockState(target.above()).is(primitive$soilProtectingCrops)||random.nextInt(5)!=0)return false;
        }
        return world.setBlockAndUpdate(target,result);
    }
}
