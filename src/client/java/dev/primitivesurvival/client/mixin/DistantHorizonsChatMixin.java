package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.PrimitiveSurvival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DH 3.3.4 drains its chat queue inside a terrain pass; glyph uploads require a closed pass. */
@Pseudo
@Mixin(targets="com.seibel.distanthorizons.common.wrappers.minecraft.MinecraftClientWrapper",remap=false)
public abstract class DistantHorizonsChatMixin {
    @Unique private static boolean primitive$chatLogged;
    @Inject(method="lambda$sendChatMessage$0",at=@At("HEAD"),cancellable=true,remap=false)
    private static void primitive$deferGlyphUpload(LocalPlayer player,String message,CallbackInfo ci){
        var client=Minecraft.getInstance();
        // schedule always queues, even on the render thread; execute could run immediately.
        client.schedule(()->{if(client.player==player)player.sendSystemMessage(Component.translatable(message));});
        if(!primitive$chatLogged){PrimitiveSurvival.LOGGER.info("PRIMITIVE_DH_CHAT_DEFERRED: native chat/glyph work moved outside the active terrain pass");primitive$chatLogged=true;}
        ci.cancel();
    }
}
