package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.InventoryRecipeBook;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class InventoryInputMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void primitive$result(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof AbstractContainerScreen<?> screen) {
            var book = InventoryRecipeBook.get(screen);
            if (book != null && (book.clickIngredient(event)||screen instanceof InventoryScreen&&book.clickResult(event))) cir.setReturnValue(true);
        }
    }
}
