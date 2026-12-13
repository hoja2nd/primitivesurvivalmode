package dev.primitivesurvival.client;

import dev.primitivesurvival.brewing.DelayedDamage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/** Tint only the occupied health which is owed; native absorption, jitter and regeneration stay native. */
public final class DelayedHearts {
    public static void draw(GuiGraphicsExtractor graphics,Player player,int health,int index,int x,int y,boolean hardcore){
        int start=Math.max(0,health-(int)Math.ceil(DelayedDamage.pending(player))),left=index*2;
        if(start>=Math.min(health,left+2))return;
        boolean half=left+1==health;
        var sprite=Identifier.withDefaultNamespace("hud/heart/frozen_"+(hardcore?"hardcore_":"")+(half?"half":"full"));
        // A single pending half on a full heart belongs on its right side.
        boolean rightOnly=start==left+1;
        if(rightOnly)graphics.enableScissor(x+4,y,x+9,y+9);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,sprite,x,y,9,9);
        if(rightOnly)graphics.disableScissor();
    }
}
