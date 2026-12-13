package dev.primitivesurvival.mixin;
import com.mojang.datafixers.util.Pair;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.equipment.ShieldRecovery;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(LivingEntity.class)
public abstract class ArmShieldUseMixin {
    @WrapMethod(method="applyItemBlocking")
    private float primitive$recoverAfterBlock(ServerLevel world,DamageSource source,float damage,Operation<Float> original){
        var entity=(LivingEntity)(Object)this;
        var shield=entity.getItemBlockingWith();
        float blocked=original.call(world,source,damage);
        // Resolve native wear, knockback and axe disabling before lowering the shield.
        if(blocked>0&&entity instanceof ServerPlayer player&&shield!=null)ShieldRecovery.afterBlock(player,shield);
        return blocked;
    }
}
