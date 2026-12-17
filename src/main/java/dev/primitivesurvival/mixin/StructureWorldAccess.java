package dev.primitivesurvival.mixin;
import net.minecraft.world.level.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StructureManager.class)
public interface StructureWorldAccess {
    @Accessor("level") LevelAccessor primitive$level();
}
