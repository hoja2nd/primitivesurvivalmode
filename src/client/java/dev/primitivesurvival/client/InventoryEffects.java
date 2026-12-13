package dev.primitivesurvival.client;

import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.*;

/** Active effects occupy the empty band above armor and hand crafting, with native tooltips. */
public final class InventoryEffects {
    public record Cell(MobEffectInstance effect,int x,int y,int size){public boolean contains(int mx,int my){return mx>=x&&mx<x+size&&my>=y&&my<y+size;}}
    public static List<Cell> layout(InventoryScreen screen){
        var player=Minecraft.getInstance().player;if(player==null)return List.of();
        var effects=player.getActiveEffects().stream().sorted().toList();if(effects.isEmpty())return List.of();
        var bounds=(ContainerScreenAccessor)screen;int tile=22,gap=2,columns=8,rows=1,available=Math.max(8,bounds.primitive$getTop()-4);
        for(;tile>8;tile--){gap=tile>=20?2:1;columns=Math.max(1,(InventoryTabs.WIDTH+gap)/(tile+gap));rows=(effects.size()+columns-1)/columns;if(rows*(tile+gap)-gap<=available)break;}
        int top=Math.max(0,bounds.primitive$getTop()-4-rows*(tile+gap)+gap);var result=new ArrayList<Cell>();
        for(int i=0;i<effects.size();i++)result.add(new Cell(effects.get(i),bounds.primitive$getLeft()+i%columns*(tile+gap),top+i/columns*(tile+gap),tile));
        return List.copyOf(result);
    }
    public static void render(InventoryScreen screen,GuiGraphicsExtractor graphics,int mouseX,int mouseY){
        var client=Minecraft.getInstance();
        for(var cell:layout(screen)){
            var effect=cell.effect();
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED,Identifier.withDefaultNamespace("container/inventory/effect_background"+(effect.isAmbient()?"_ambient":"")),cell.x(),cell.y(),cell.size(),cell.size());
            int icon=Math.min(18,cell.size()-2),inset=(cell.size()-icon)/2;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED,Hud.getMobEffectSprite(effect.getEffect()),cell.x()+inset,cell.y()+inset,icon,icon);
            if(cell.contains(mouseX,mouseY)){
                var name=effect.getEffect().value().getDisplayName().copy();
                if(effect.getAmplifier()>=1&&effect.getAmplifier()<=9)name.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level."+(effect.getAmplifier()+1)));
                graphics.setTooltipForNextFrame(client.font,List.of(name,MobEffectUtil.formatDuration(effect,1,client.level.tickRateManager().tickrate())),Optional.empty(),mouseX,mouseY);
            }
        }
    }
}
