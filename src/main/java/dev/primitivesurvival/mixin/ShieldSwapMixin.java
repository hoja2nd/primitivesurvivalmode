package dev.primitivesurvival.mixin;
import dev.primitivesurvival.equipment.ArmShield;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ShieldSwapMixin {
    @Shadow public ServerPlayer player;
    @Inject(method="handleUseItem",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;isEmpty()Z",ordinal=0),cancellable=true)
    private void primitive$useVirtualShield(net.minecraft.network.protocol.game.ServerboundUseItemPacket packet,CallbackInfo ci){
        // After native thread/client-loaded/sequence acknowledgement and activity checks,
        // but before the empty physical offhand would discard this vanilla use packet.
        if(packet.hand()==InteractionHand.OFF_HAND&&ArmShield.equipped(player)){
            float yaw=net.minecraft.util.Mth.wrapDegrees(packet.yRot()),pitch=net.minecraft.util.Mth.wrapDegrees(packet.xRot());
            if(Float.isFinite(yaw)&&Float.isFinite(pitch))player.absSnapRotationTo(yaw,pitch);
            ArmShield.start(player);ci.cancel();
        }
    }
    @Inject(method="handlePlayerAction",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V"),cancellable=true)
    private void primitive$equipFromSwap(ServerboundPlayerActionPacket packet,CallbackInfo ci){
        if(packet.getAction()==ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND&&!player.isSpectator()&&ArmShield.shield(player.getMainHandItem())){
            var previous=ArmShield.get(player);ArmShield.set(player,player.getMainHandItem());player.setItemInHand(InteractionHand.MAIN_HAND,previous);player.stopUsingItem();player.inventoryMenu.broadcastChanges();ci.cancel();
        }
    }
}
