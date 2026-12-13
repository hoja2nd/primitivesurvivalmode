package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.CampProperty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractContainerMenu.class)
public abstract class CampStorageClickMixin {
    @Inject(method="clicked",at=@At("HEAD"))
    private void primitive$beforeTake(int slot,int button,ContainerInput input,Player player,CallbackInfo ci){CampProperty.beforeClick((AbstractContainerMenu)(Object)this,player);}
    @Inject(method="clicked",at=@At("RETURN"))
    private void primitive$afterTake(int slot,int button,ContainerInput input,Player player,CallbackInfo ci){CampProperty.afterClick((AbstractContainerMenu)(Object)this,player);}
}
