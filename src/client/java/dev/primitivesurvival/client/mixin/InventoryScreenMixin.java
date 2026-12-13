package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.InventoryEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
    @Redirect(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/EffectsInInventory;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
    private void primitive$moveEffects(EffectsInInventory effects,GuiGraphicsExtractor graphics,int mouseX,int mouseY){}
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void primitive$effectsAbove(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float delta,CallbackInfo ci){InventoryEffects.render((InventoryScreen)(Object)this,graphics,mouseX,mouseY);dev.primitivesurvival.client.MolarDisplay.render((InventoryScreen)(Object)this,graphics,mouseX,mouseY);}
    @Inject(method="showsActiveEffects",at=@At("HEAD"),cancellable=true)
    private void primitive$effectsVisible(CallbackInfoReturnable<Boolean> ci){ci.setReturnValue(true);}
    @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
    private void primitive$title(GuiGraphicsExtractor g, int mx, int my, CallbackInfo ci) {
        g.text(Minecraft.getInstance().font, net.minecraft.network.chat.Component.translatable("container.crafting"), 98, 5, 0xFF404040, false);
        ci.cancel();
    }
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void primitive$inventory(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
        var screen = (InventoryScreen)(Object)this;
        int x = ((ContainerScreenAccessor)this).primitive$getLeft(), y = ((ContainerScreenAccessor)this).primitive$getTop();
        InventoryRecipeBook.panel(g, x, y, 190, 166);
        for (var slot : screen.getMenu().slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFFFFFFFF);
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 16, y + slot.y + 16, 0xFF373737);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
        g.text(Minecraft.getInstance().font, "›", x + 154, y + 38, 0xFF404040, false);
        InventoryScreen.extractEntityInInventoryFollowsMouse(g,x+26,y+8,x+75,y+61,24,0.0625F,mx,my,Minecraft.getInstance().player);
        var book = InventoryRecipeBook.get(screen); if (book != null) book.draw(g, mx, my);
        ci.cancel();
    }
}
