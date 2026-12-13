package dev.primitivesurvival.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The same native item-alpha silhouettes at the native inventory slot size. */
public final class SlotHints {
    private static final Identifier BOTTLE=Identifier.parse("primitive_survival:slot_hints/bottle"),POT=Identifier.parse("primitive_survival:slot_hints/pot"),BELLOWS=Identifier.parse("primitive_survival:slot_hints/bellows");
    public static void bottle(GuiGraphicsExtractor g,int x,int y){g.blitSprite(RenderPipelines.GUI_TEXTURED,BOTTLE,x,y,16,16);}
    public static void pot(GuiGraphicsExtractor g,int x,int y){g.blitSprite(RenderPipelines.GUI_TEXTURED,POT,x,y,16,16);}
    public static void bellows(GuiGraphicsExtractor g,int x,int y){g.blitSprite(RenderPipelines.GUI_TEXTURED,BELLOWS,x,y,16,16);}
}
