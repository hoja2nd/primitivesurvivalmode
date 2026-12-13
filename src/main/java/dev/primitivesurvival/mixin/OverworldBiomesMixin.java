package dev.primitivesurvival.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Keep every native climate point and its order, replacing only the pale garden's identity. */
@Mixin(OverworldBiomeBuilder.class)
public abstract class OverworldBiomesMixin {
    @ModifyVariable(method="addBiomes",at=@At("HEAD"),argsOnly=true)
    private Consumer<Pair<Climate.ParameterPoint,ResourceKey<Biome>>> primitive$withoutPaleGarden(Consumer<Pair<Climate.ParameterPoint,ResourceKey<Biome>>> output){
        return point->output.accept(point.getSecond().equals(Biomes.PALE_GARDEN)?point.mapSecond(ignored->Biomes.DARK_FOREST):point);
    }
}
