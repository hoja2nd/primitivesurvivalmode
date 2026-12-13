package dev.primitivesurvival.mixin;

import dev.primitivesurvival.Embers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class EmberEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void primitive$expireEmber(CallbackInfo ci) {
        var entity = (ItemEntity)(Object)this;
        if (entity.level() instanceof ServerLevel level) { Embers.tick(entity.getItem(), level); if(dev.primitivesurvival.fire.HeldFireWater.wet(level,entity.position()))dev.primitivesurvival.tobacco.Tobacco.extinguish(entity.getItem()); dev.primitivesurvival.tobacco.Tobacco.update(entity.getItem(),0); if(entity.getItem().isEmpty()) entity.discard(); }
    }
}
