package dev.primitivesurvival.client;

import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Six compact status icons per row, anchored above food and clear of air/vehicle health. */
public final class EffectHud {
    public static final int SIZE=12,STEP=14,COLUMNS=6;
    public static void render(Minecraft client,GuiGraphicsExtractor graphics){
        var player=client.player;if(player==null||client.gui.screen()!=null&&client.gui.screen().showsActiveEffects())return;
        var effects=player.getActiveEffects().stream().filter(MobEffectInstance::showIcon).sorted(Comparator.<MobEffectInstance>naturalOrder().reversed()).toList();
        int right=graphics.guiWidth()/2+91,base=graphics.guiHeight()-53;
        if(player.getAirSupply()<player.getMaxAirSupply()||player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER))base-=20;
        if(player.getVehicle() instanceof LivingEntity vehicle){int rows=Math.min(3,Mth.ceil(vehicle.getMaxHealth()/20));base-=Math.max(0,rows-1)*10;}
        for(int i=0;i<effects.size();i++)drawIcon(graphics,effects.get(i),right-SIZE-i%COLUMNS*STEP,base-i/COLUMNS*STEP);
    }
    private static void drawIcon(GuiGraphicsExtractor graphics,MobEffectInstance effect,int x,int y){
        int edge=effect.getEffect().value().isBeneficial()?0xFF8B987B:0xFFAA7568;
        graphics.fill(x,y,x+SIZE,y+SIZE,0xB5181B19);graphics.fill(x,y+SIZE-1,x+SIZE,y+SIZE,edge);
        float alpha=1;
        if(!effect.isAmbient()&&effect.endsWithin(200)){
            int ticks=effect.getDuration(),seconds=10-ticks/20;
            alpha=Mth.clamp(Mth.clamp(ticks/50F*.5F,0,.5F)+Mth.cos(ticks*(float)Math.PI/5)*Mth.clamp(seconds/10F*.25F,0,.25F),0,1);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,Hud.getMobEffectSprite(effect.getEffect()),x+1,y+1,10,10,ARGB.white(alpha));
    }
}
