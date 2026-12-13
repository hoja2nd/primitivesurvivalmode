package dev.primitivesurvival.mixin;
import dev.primitivesurvival.world.TroughWater;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Feed contained water into native movement/splash/jump/eye-fluid handling without a leaking fluid block. */
@Mixin(EntityFluidInteraction.class)
public abstract class TroughFluidInteractionMixin {
    @Unique private double primitive$waterHeight;
    @Unique private boolean primitive$eyesInWater;
    @Inject(method="update",at=@At("RETURN"),cancellable=true)
    private void contained(Entity entity,boolean ignoreCurrent,CallbackInfoReturnable<Boolean> ci){var contact=TroughWater.contact(entity);primitive$waterHeight=contact.height();primitive$eyesInWater=contact.eyes();if(primitive$waterHeight>0)ci.setReturnValue(true);}
    @Inject(method="getFluidHeight",at=@At("RETURN"),cancellable=true)
    private void height(TagKey<Fluid> tag,CallbackInfoReturnable<Double> ci){if(primitive$waterHeight>0&&TroughWater.waterTag(tag))ci.setReturnValue(Math.max(ci.getReturnValue(),primitive$waterHeight));}
    @Inject(method="isEyeInFluid",at=@At("RETURN"),cancellable=true)
    private void eyes(TagKey<Fluid> tag,CallbackInfoReturnable<Boolean> ci){if(primitive$eyesInWater&&TroughWater.waterTag(tag))ci.setReturnValue(true);}
}
