package dev.primitivesurvival.mixin;

import dev.primitivesurvival.storage.MaterialPouch;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerPouchMixin {
    @Inject(method="getProjectile",at=@At("RETURN"),cancellable=true)
    private void primitive$pouchArrow(ItemStack weapon,CallbackInfoReturnable<ItemStack> result){
        if(result.getReturnValue().isEmpty()&&weapon.getItem() instanceof ProjectileWeaponItem projectileWeapon){
            result.setReturnValue(MaterialPouch.arrow((Player)(Object)this,projectileWeapon.getAllSupportedProjectiles()));
        }
    }
    @Inject(method = "dropEquipment", at = @At("TAIL"))
    private void primitive$dropPouch(ServerLevel level, CallbackInfo ci) {
        if((Object)this instanceof ServerPlayer player){MaterialPouch.dropOnDeath(player,level);dev.primitivesurvival.equipment.ArmShield.drop(player,level);}
    }
}
