package dev.primitivesurvival.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class ArmorOverflowMixin {
    @Inject(method="extractArmor",at=@At("TAIL"))
    private static void primitive$extraArmor(GuiGraphicsExtractor graphics,Player player,int base,int rows,int height,int left,CallbackInfo ci){
        int extra=player.getArmorValue()-20;
        int y=base-(rows-1)*height-20;
        for(int i=0;i<extra;i+=2){
            var sprite=Identifier.withDefaultNamespace(i+1==extra?"hud/armor_half":"hud/armor_full");
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED,sprite,left+(i%20)*4,y-(i/20)*10,9,9);
        }
    }
}
