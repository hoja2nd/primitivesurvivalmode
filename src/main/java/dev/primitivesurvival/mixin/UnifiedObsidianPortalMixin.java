package dev.primitivesurvival.mixin;
import java.util.function.Predicate;
import dev.primitivesurvival.world.Geology;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PortalShape.class)
public abstract class UnifiedObsidianPortalMixin {
    @Shadow @Final @Mutable public static Predicate<BlockState> FRAME;
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void primitive$preserveFrameFunction(CallbackInfo ci){var original=FRAME;FRAME=state->original.test(state)||state.is(Geology.ROCKS.get("obsidian"));}
}
