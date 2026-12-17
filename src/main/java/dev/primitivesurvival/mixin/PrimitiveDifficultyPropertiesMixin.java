package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.world.Difficulty;
import java.util.Properties;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.*;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DedicatedServerProperties.class)
public abstract class PrimitiveDifficultyPropertiesMixin implements InitialChoice {
    @Unique private Choice primitive$choice;
    @Override public Choice primitive$initial(){return primitive$choice;}
    @ModifyExpressionValue(method="<init>",at=@At(value="FIELD",target="Lnet/minecraft/world/Difficulty;EASY:Lnet/minecraft/world/Difficulty;"))
    private Difficulty primitive$default(Difficulty original, Properties settings){
        String value=settings.getProperty("difficulty","ancient");
        if(value.equalsIgnoreCase("primitive"))primitive$choice=Choice.PRIMITIVE;
        if(value.equalsIgnoreCase("ancient"))primitive$choice=Choice.ANCIENT;
        return Difficulty.NORMAL;
    }
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$keepName(Properties settings,CallbackInfo ci){
        if(primitive$choice==null)primitive$choice=Choice.of(((DedicatedServerProperties)(Object)this).difficulty.get(),false);
        else settings.setProperty("difficulty",primitive$choice.name().toLowerCase(java.util.Locale.ROOT));
    }
}
