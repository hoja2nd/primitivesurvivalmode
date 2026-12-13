package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.InventoryTabs;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A container-close packet between inventory tabs must not recenter the OS/game cursor. */
@Mixin(MouseHandler.class)
public abstract class InventoryTabCursorMixin {
    @Inject(method="grabMouse",at=@At("HEAD"),cancellable=true)
    private void primitive$keepTabCursor(CallbackInfo ci){if(InventoryTabs.preserveCursor())ci.cancel();}
}
