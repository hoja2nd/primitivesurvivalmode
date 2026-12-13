package dev.primitivesurvival.mixin;
import dev.primitivesurvival.fire.Torches;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemEntity.class)
public abstract class TorchEntityMixin {
    @Inject(method="tick",at=@At("HEAD"))
    private void primitive$realTimeTorch(CallbackInfo ci){var entity=(ItemEntity)(Object)this;dev.primitivesurvival.world.VanillaReplacements.itemEntity(entity);if(!entity.level().isClientSide()&&(Torches.is(entity.getItem())||dev.primitivesurvival.fire.Lanterns.is(entity.getItem()))){var after=Torches.tick(entity.getItem(),dev.primitivesurvival.fire.LightingClock.now());if(after!=entity.getItem())entity.setItem(after);}}
    @Inject(method="tick",at=@At("TAIL"))
    private void primitive$waterExtinguishes(CallbackInfo ci){
        var entity=(ItemEntity)(Object)this;if(entity.level().isClientSide()||!entity.isInWater())return;
        var stack=entity.getItem();long now=dev.primitivesurvival.fire.LightingClock.now();
        if(Torches.is(stack))entity.setItem(Torches.extinguish(stack,now));
        else if(dev.primitivesurvival.fire.Lanterns.burning(stack,now))entity.setItem(dev.primitivesurvival.fire.Lanterns.extinguish(stack,now));
    }
}
