package dev.primitivesurvival.test.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.FirstPersonGripArm;
import dev.primitivesurvival.test.Smoking2821ScreenChecks;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(SubmitNodeStorage.class)
public abstract class Smoking2821SkinProbeMixin {
    @Inject(method="submitModel",at=@At("HEAD")) private <S> void actual(Model<? super S> model,S state,PoseStack pose,RenderType render,int light,int overlay,int tint,UvMapping uv,int outline,CallbackInfo ci){if(model instanceof FirstPersonGripArm arm)Smoking2821ScreenChecks.capture(arm,pose);}
}
