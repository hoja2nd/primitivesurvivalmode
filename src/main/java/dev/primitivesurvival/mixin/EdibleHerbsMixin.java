package dev.primitivesurvival.mixin;

import dev.primitivesurvival.brewing.EdibleHerbs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Consumable.class)
public abstract class EdibleHerbsMixin {
    @Inject(method="onConsume",at=@At("HEAD"))
    private void primitive$herb(Level level,LivingEntity eater,ItemStack stack,CallbackInfoReturnable<ItemStack> cir){EdibleHerbs.consume(eater,stack);}
}
