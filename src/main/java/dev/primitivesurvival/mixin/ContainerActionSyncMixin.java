package dev.primitivesurvival.mixin;

import dev.primitivesurvival.EmberCopies;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reconcile native slot/cursor prediction after clicks involving changing timer/wear data. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ContainerActionSyncMixin {
    @Shadow public ServerPlayer player;
    @Inject(method="handleContainerClick",at=@At("TAIL"))
    private void primitive$confirmContainer(ServerboundContainerClickPacket packet,CallbackInfo ci){
        EmberCopies.changed(player.containerMenu,player);
    }
    @Inject(method={"handleUseItem","handleUseItemOn","handleInteract"},at=@At("RETURN"))
    private void primitive$confirmUse(CallbackInfo ci){EmberCopies.changed(player.containerMenu,player);}
}
