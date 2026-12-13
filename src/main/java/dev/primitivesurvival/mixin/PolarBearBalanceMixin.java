package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.Wildlife;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PolarBear.class)
public abstract class PolarBearBalanceMixin {
    @Unique private static final String BALANCED = "PrimitivePolarBearBalance";
    @Unique private static final String BALANCE_VERSION = "PrimitivePolarBearBalanceVersion";
    @Unique private static final int CURRENT_BALANCE_VERSION = 3;
    @Unique private static final double HEALTH = 52, SPEED = .28, DAMAGE = 12;

    @Inject(method="createAttributes", at=@At("RETURN"))
    private static void primitive$defaults(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        cir.getReturnValue().add(Attributes.SCALE, Wildlife.POLAR_BEAR_SCALE)
            .add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, SPEED).add(Attributes.ATTACK_DAMAGE, DAMAGE);
    }

    @Inject(method="<init>", at=@At("TAIL"))
    private void primitive$sizeAtCreation(CallbackInfo ci) {
        ((PolarBear)(Object)this).refreshDimensions();
    }

    @Inject(method="readAdditionalSaveData", at=@At("TAIL"))
    private void primitive$upgradeSavedBear(ValueInput input, CallbackInfo ci) {
        var bear = (PolarBear)(Object)this;
        int version = input.getIntOr(BALANCE_VERSION, 0);
        if (bear.level().isClientSide() || version >= CURRENT_BALANCE_VERSION) return;

        // Vanilla saves can omit maximum health when it has never been changed.
        boolean savedMaximum = input.listOrEmpty("attributes", AttributeInstance.Packed.CODEC).stream()
            .anyMatch(attribute -> attribute.attribute().is(Attributes.MAX_HEALTH));
        // Older saves can omit the attribute. Recover the default from their balance revision.
        float oldMaximum = version == 2 ? 48F : input.getBooleanOr(BALANCED, false) ? 80F : 30F;
        if (savedMaximum) oldMaximum = bear.getMaxHealth();
        float fraction = Mth.clamp(input.getFloatOr("Health", bear.getHealth()) / oldMaximum, 0, 1);
        bear.getAttribute(Attributes.SCALE).setBaseValue(Wildlife.POLAR_BEAR_SCALE);
        bear.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        bear.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED);
        bear.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE);
        bear.setHealth(bear.getMaxHealth() * fraction);
        bear.refreshDimensions();
    }

    @Inject(method="addAdditionalSaveData", at=@At("TAIL"))
    private void primitive$markBalanced(ValueOutput output, CallbackInfo ci) {
        output.putBoolean(BALANCED, true);
        output.putInt(BALANCE_VERSION, CURRENT_BALANCE_VERSION);
    }
}
