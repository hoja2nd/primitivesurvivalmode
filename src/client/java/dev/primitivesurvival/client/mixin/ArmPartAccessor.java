package dev.primitivesurvival.client.mixin;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(ModelPart.class)
public interface ArmPartAccessor {
    @Accessor("cubes") List<ModelPart.Cube> primitive$cubes();
    @Accessor("children") Map<String,ModelPart> primitive$children();
}
