package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.TabletScreens;
import dev.primitivesurvival.records.ClayTablets;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BookEditScreen.class)
public abstract class TabletPageLimitMixin {
    @Inject(method="appendPageToBook",at=@At("HEAD"),cancellable=true)
    private void primitive$twoPages(CallbackInfo ci){if((Object)this instanceof TabletScreens.Editor&&((TabletBookAccess)this).primitive$tabletPages().size()>=ClayTablets.MAX_PAGES)ci.cancel();}
    @Inject(method="updateButtonVisibility",at=@At("TAIL"))
    private void primitive$lastSide(CallbackInfo ci){if((Object)this instanceof TabletScreens.Editor){var a=(TabletBookAccess)this;a.primitive$tabletForward().visible=a.primitive$tabletPage()<ClayTablets.MAX_PAGES-1;}}
}
