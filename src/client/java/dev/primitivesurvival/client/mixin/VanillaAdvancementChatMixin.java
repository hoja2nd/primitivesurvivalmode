package dev.primitivesurvival.client.mixin;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class VanillaAdvancementChatMixin {
    @Inject(method="handleSystemChat",at=@At("HEAD"),cancellable=true)
    private void primitive$hideVanilla(ClientboundSystemChatPacket packet,CallbackInfo ci){if(packet.content().getContents() instanceof TranslatableContents text&&text.getKey().startsWith("chat.type.advancement."))ci.cancel();}
}
