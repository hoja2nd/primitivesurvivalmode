package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.equipment.ArmShield;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class ShieldInputMixin {
    @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true)
    private void primitive$defenseFirst(CallbackInfo ci){var client=(Minecraft)(Object)this;
        if(client.player==null||client.gameMode==null||client.gui.screen()!=null)return;
        if(client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof dev.primitivesurvival.carcass.CarcassEntity){
            client.gameMode.interact(client.player,hit.getEntity(),hit,InteractionHand.MAIN_HAND);ci.cancel();return;
        }
    }
}
