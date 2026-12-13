package dev.primitivesurvival.mixin;

import dev.primitivesurvival.tribes.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class CampLivestockRideMixin {
    @Inject(method="startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z",at=@At("HEAD"),cancellable=true)
    private void primitive$wildHorseNeedsBola(Entity mount,boolean force,boolean sendEvent,CallbackInfoReturnable<Boolean> ci){
        if((Object)this instanceof ServerPlayer player&&dev.primitivesurvival.mounts.Mounts.requiresBola(mount)&&mount instanceof net.minecraft.world.entity.animal.equine.AbstractHorse horse&&!dev.primitivesurvival.mounts.Mounts.state(horse).allowsRider(player))ci.setReturnValue(false);
    }
    @Inject(method="canSprint",at=@At("HEAD"),cancellable=true)
    private void primitive$equineSprintKey(CallbackInfoReturnable<Boolean> ci){if(dev.primitivesurvival.mounts.Mounts.requiresBola((Entity)(Object)this))ci.setReturnValue(true);}
    @Inject(method="addPassenger",at=@At("TAIL"))
    private void primitive$livestockMounted(Entity passenger,CallbackInfo ci){
        var animal=(Entity)(Object)this;
        if(passenger instanceof ServerPlayer player&&player.getVehicle()==animal){
            var camp=CampLivestock.owner(animal);
            if(camp!=null)CampProperty.anger(player,camp);
        }
    }
}
