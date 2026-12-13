package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.client.EffectHud;
import dev.primitivesurvival.test.FoliagePolishClientTest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(EffectHud.class)
public abstract class EffectHudProbeMixin {
    @Inject(method="render",at=@At("HEAD"))
    private static void primitive$frame(Minecraft client,GuiGraphicsExtractor graphics,CallbackInfo ci){FoliagePolishClientTest.ICONS.clear();FoliagePolishClientTest.guiWidth=graphics.guiWidth();FoliagePolishClientTest.guiHeight=graphics.guiHeight();}
    @Inject(method="drawIcon",at=@At("TAIL"))
    private static void primitive$point(GuiGraphicsExtractor graphics,MobEffectInstance effect,int x,int y,CallbackInfo ci){FoliagePolishClientTest.ICONS.put(effect.getEffect().unwrapKey().orElseThrow().identifier().toString(),new FoliagePolishClientTest.Point(x,y));}
}
