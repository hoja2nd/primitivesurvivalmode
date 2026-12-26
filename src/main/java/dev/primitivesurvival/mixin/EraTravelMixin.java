package dev.primitivesurvival.mixin;

import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class EraTravelMixin {
    @Inject(method="teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",at=@At("HEAD"),cancellable=true)
    private void primitive$travel(TeleportTransition transition,CallbackInfoReturnable<ServerPlayer> cir){
        var player=(ServerPlayer)(Object)this;
        var target=transition.newLevel().dimension();
        if(target==player.level().dimension()||player.isCreative()||player.isSpectator())return;
        if(target==Level.END&&!dev.primitivesurvival.dimensions.EndAccess.commanded(player)
                ||target==Level.NETHER&&PrimitiveDifficulty.realistic(player.level()))cir.setReturnValue(null);
    }
}
