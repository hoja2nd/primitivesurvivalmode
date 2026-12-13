package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.test.Cigar2820ClientCases;
import net.minecraft.client.gui.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GuiGraphicsExtractor.class)
public abstract class Cigar2820GuiProbeMixin {
    @Inject(method="itemCount",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"))
    private void count(Font font,ItemStack stack,int x,int y,String text,CallbackInfo ci){Cigar2820ClientCases.countDraw(stack);}
}
