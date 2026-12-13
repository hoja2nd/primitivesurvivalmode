package dev.primitivesurvival.mixin;
import dev.primitivesurvival.equipment.ArmShield;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BlocksAttacks.class)
public abstract class ArmShieldDamageMixin {
    @Inject(method="hurtBlockingItem",at=@At("HEAD"),cancellable=true)
    private void primitive$separateDurability(Level world,ItemStack item,LivingEntity user,InteractionHand hand,float damage,CallbackInfo ci){
        if(user instanceof ServerPlayer p&&item==ArmShield.get(p)){
            int wear=((BlocksAttacks)(Object)this).itemDamage().apply(damage);
            if(wear>0)item.hurtAndBreak(wear,p.level(),p,broken->ArmShield.set(p,ItemStack.EMPTY));
            ArmShield.set(p,item);ci.cancel();
        }
    }
}
