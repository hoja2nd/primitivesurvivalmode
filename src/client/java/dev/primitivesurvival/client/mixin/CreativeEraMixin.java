package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeTabs.class)
public abstract class CreativeEraMixin {
    @Shadow private static CreativeModeTab.ItemDisplayParameters CACHED_PARAMETERS;
    @Unique private static boolean primitive$lastEra;
    @Inject(method="tryRebuildTabContents",at=@At("HEAD"))
    private static void primitive$rebuild(CallbackInfoReturnable<Boolean> cir){
        if(primitive$lastEra!=PrimitiveDifficulty.clientRealistic()){
            CACHED_PARAMETERS=null;
            primitive$lastEra=PrimitiveDifficulty.clientRealistic();
        }
    }
}
