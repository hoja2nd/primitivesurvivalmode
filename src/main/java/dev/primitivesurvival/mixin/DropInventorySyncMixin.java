package dev.primitivesurvival.mixin;

import dev.primitivesurvival.EmberCopies;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native drop prediction marks the selected slot as already sent. Timed components can
 * race that prediction, so reconcile once after the action, never by removing a second item. */
@Mixin(ServerPlayer.class)
public abstract class DropInventorySyncMixin {
    @Inject(method="drop(Z)V",at=@At("TAIL"))
    private void primitive$confirmDrop(boolean all,CallbackInfo ci){
        var player=(ServerPlayer)(Object)this;
        player.inventoryMenu.sendAllDataToRemote();
        EmberCopies.changed(player.containerMenu,player);
    }
}
