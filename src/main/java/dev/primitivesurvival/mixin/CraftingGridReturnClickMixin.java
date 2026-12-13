package dev.primitivesurvival.mixin;

import dev.primitivesurvival.crafting.CraftingGridReturns;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class CraftingGridReturnClickMixin {
    @Inject(method="clicked",at=@At("HEAD"))
    private void primitive$rememberSource(int slot,int button,ContainerInput input,Player player,CallbackInfo ci){
        CraftingGridReturns.beforeClick((AbstractContainerMenu)(Object)this,player);
    }
}
