package dev.primitivesurvival.mixin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Wolf.class)
public abstract class NativeWolfMixin {
    @Unique private dev.primitivesurvival.entities.WildlifeConfig.Profile primitive$wolfProfile;
    @Unique private void primitive$balance(){
        var wolf=(Wolf)(Object)this;
        dev.primitivesurvival.entities.Wildlife.balanceWolf(wolf);
        primitive$wolfProfile=dev.primitivesurvival.entities.WildlifeConfig.get("wolf");
    }
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$wildSize(CallbackInfo ci){var wolf=(Wolf)(Object)this;primitive$balance();wolf.getAttribute(Attributes.SCALE).setBaseValue(dev.primitivesurvival.entities.Wildlife.WOLF_SCALE);wolf.refreshDimensions();}
    @Inject(method="applyTamingSideEffects",at=@At("TAIL"))
    private void primitive$tameBalance(CallbackInfo ci){primitive$balance();}
    @Inject(method="aiStep",at=@At("HEAD"))
    private void primitive$reloadBalance(CallbackInfo ci){
        if(!((Wolf)(Object)this).level().isClientSide()&&primitive$wolfProfile!=dev.primitivesurvival.entities.WildlifeConfig.get("wolf"))primitive$balance();
    }
    @Inject(method="getTexture",at=@At("HEAD"),cancellable=true)
    private void primitive$angryCoat(CallbackInfoReturnable<Identifier> cir){
        var wolf=(Wolf)(Object)this;var variant=wolf.get(DataComponents.WOLF_VARIANT).value();cir.setReturnValue((wolf.isBaby()?variant.babyInfo():variant.adultInfo()).angry().texturePath());
    }
}
