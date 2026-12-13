package dev.primitivesurvival.mixin;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(FoodData.class)
public interface FoodDataAccessor {
    @Accessor("exhaustionLevel") void primitive$exhaustion(float value);
}
