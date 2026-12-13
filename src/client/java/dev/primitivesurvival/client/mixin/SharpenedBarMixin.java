package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.combat.Sharpening;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class SharpenedBarMixin {
    @Inject(method="itemBar",at=@At("RETURN"))
    private void primitive$edgeOverlay(ItemStack stack,int x,int y,CallbackInfo ci){
        int width=Sharpening.barWidth(stack);
        if(width>0){int end=x+2+Math.max(1,stack.getBarWidth());int visible=Math.min(width,Math.max(1,stack.getBarWidth()));((GuiGraphicsExtractor)(Object)this).fill(end-visible,y+13,end,y+14,Sharpening.BLUE);}
    }
}
