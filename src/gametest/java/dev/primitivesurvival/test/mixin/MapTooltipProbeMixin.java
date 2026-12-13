package dev.primitivesurvival.test.mixin;
import java.util.List;
import dev.primitivesurvival.test.Map277ClientTest;
import net.minecraft.client.gui.*;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GuiGraphicsExtractor.class)
public abstract class MapTooltipProbeMixin {
    @Inject(method="setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/Identifier;)V",at=@At("HEAD"))
    private void tooltip(Font font,List<? extends FormattedCharSequence> lines,int x,int y,Identifier style,CallbackInfo ci){Map277ClientTest.tooltip(lines);}
}
