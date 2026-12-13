package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.client.LogLeashVisual;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.LeashFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LeashFeatureRenderer.class)
public abstract class LogLeashPixelsMixin {
    @ModifyConstant(method="prepare",constant=@Constant(intValue=24),require=2)
    private int primitive$worldPixelCount(int vanilla,LeashFeatureRenderer.Submit submit){
        return LogLeashVisual.steps(submit.leashState(),vanilla);
    }

    @ModifyExpressionValue(method="addVertexPair",at=@At(value="CONSTANT",args="floatValue=24.0"))
    private static float primitive$worldPixelDivisor(float vanilla,@Local(argsOnly=true)EntityRenderState.LeashState line){
        return LogLeashVisual.steps(line,(int)vanilla);
    }
}
