package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.combat.HumanoidReach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HumanoidAttackPacketMixin {
    @Shadow public ServerPlayer player;

    // The native packet check allows three extra blocks of movement tolerance.
    @ModifyExpressionValue(method="handleAttack", at=@At(value="INVOKE",
        target="Lnet/minecraft/server/level/ServerPlayer;isWithinAttackRange(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/AABB;D)Z"))
    private boolean primitive$checkMeleeHit(boolean allowed, @Local Entity target) {
        return allowed && (player.isCreative() || !HumanoidReach.applies(target) || HumanoidReach.reaches(player, target));
    }
}
