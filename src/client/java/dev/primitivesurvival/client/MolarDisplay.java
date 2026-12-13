package dev.primitivesurvival.client;

import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.tribes.MolarReputation;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A bound counter beside the native offhand. It has no slot, cursor stack or transfer action. */
public final class MolarDisplay {
    public static final Identifier ICON=Identifier.parse("primitive_survival:textures/gui/barbarian_molar.png");
    public static void icon(GuiGraphicsExtractor g,int x,int y){g.blit(RenderPipelines.GUI_TEXTURED,ICON,x,y,0,0,16,16,16,16);}
    public static void render(InventoryScreen screen,GuiGraphicsExtractor g,int mx,int my){
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        var shield=screen.getMenu().getSlot(45);var bounds=(ContainerScreenAccessor)screen;var count="x"+MolarReputation.count(mc.player);
        int x=bounds.primitive$getLeft()+shield.x-Math.max(47,22+mc.font.width(count)),y=bounds.primitive$getTop()+shield.y;
        icon(g,x,y);g.text(mc.font,count,x+18,y+4,0xff777777,false);
        if(mx>=x&&mx<x+Math.max(42,18+mc.font.width(count))&&my>=y&&my<y+16)g.setTooltipForNextFrame(mc.font,List.of(Component.translatable("primitive.molar.name"),Component.translatable("primitive.molar.reputation",MolarReputation.count(mc.player))),Optional.empty(),mx,my);
    }
}
