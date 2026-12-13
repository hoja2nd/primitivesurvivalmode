package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.tobacco.Cigars;
import net.minecraft.client.gui.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GuiGraphicsExtractor.class)
public abstract class CigarCountMixin {
    @Inject(method="itemCount",at=@At("HEAD"),cancellable=true)
    private void primitive$activeCigarGauge(Font font,ItemStack stack,int x,int y,String count,CallbackInfo ci){if(Cigars.active(stack))ci.cancel();}
}
