package dev.primitivesurvival.mixin;

import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetherFortressStructure.class)
public abstract class FortressSpawnsMixin {
    @Shadow @Final @Mutable public static WeightedList<SpawnerData> FORTRESS_ENEMIES;
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void primitive$residents(CallbackInfo ci) {
        FORTRESS_ENEMIES=WeightedList.<SpawnerData>builder()
            .add(new SpawnerData(EntityTypes.BLAZE,new UniformInt(2,3)),10)
            .add(new SpawnerData(EntityTypes.PIGLIN,new ConstantInt(1)),15)
            .add(new SpawnerData(EntityTypes.MAGMA_CUBE,new ConstantInt(1)),3).build();
    }
}
