package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.InventoryTabs;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class InventoryTabScreenMixin {
    @Inject(method="setScreen",at=@At("TAIL"))
    private void primitive$restoreTabCursor(Screen screen,CallbackInfo ci){if(screen!=null)InventoryTabs.finishSwitch(screen);}
}
