package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.appearance.AppearanceClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractClientPlayer.class)
public abstract class AppearancePlayerMixin {
    @Inject(method="getSkin",at=@At("RETURN"),cancellable=true)
    private void primitive$characterSkin(CallbackInfoReturnable<PlayerSkin> cir){cir.setReturnValue(AppearanceClient.skin(((AbstractClientPlayer)(Object)this).getUUID(),cir.getReturnValue()));}
}
