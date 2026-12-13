package dev.primitivesurvival.mixin;
import dev.primitivesurvival.combat.WeaponInteractions;
import dev.primitivesurvival.tribes.TribeNpc;
import net.minecraft.world.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class NpcWeaponInteractionMixin {
    @Inject(method="interact",at=@At("HEAD"),cancellable=true)
    private void primitive$weaponBeforeNpc(Player p,InteractionHand hand,Vec3 at,CallbackInfoReturnable<InteractionResult> ci){
        var mob=(Mob)(Object)this;
        if(mob instanceof TribeNpc&&WeaponInteractions.held(p))ci.setReturnValue(InteractionResult.PASS);
        else if(WeaponInteractions.untiedWildHorse(mob))ci.setReturnValue(WeaponInteractions.held(p)?InteractionResult.PASS:InteractionResult.CONSUME);
    }
}
