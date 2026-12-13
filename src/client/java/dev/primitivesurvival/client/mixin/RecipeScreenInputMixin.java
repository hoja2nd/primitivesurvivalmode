package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.InventoryRecipeBook;
import net.minecraft.client.gui.screens.inventory.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractRecipeBookScreen.class)
public abstract class RecipeScreenInputMixin {
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void primitive$bookBounds(double mx, double my, int x, int y, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof InventoryScreen screen) {
            var book = InventoryRecipeBook.get(screen);
            if (book != null && book.contains(mx, my)) cir.setReturnValue(false);
        }
    }
}
