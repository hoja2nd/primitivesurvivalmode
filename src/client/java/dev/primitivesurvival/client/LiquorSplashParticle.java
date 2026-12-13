package dev.primitivesurvival.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ColorParticleOption;

/** Reuses native splash sprites, with liquor color and ballistic droplets instead of fluid blocks. */
public final class LiquorSplashParticle extends WaterDropParticle {
    private LiquorSplashParticle(ClientLevel w,double x,double y,double z,TextureAtlasSprite sprite,ColorParticleOption color,double vx,double vy,double vz){
        super(w,x,y,z,sprite);setColor(color.getRed(),color.getGreen(),color.getBlue());xd=vx;yd=vy;zd=vz;lifetime=20;gravity=.06F;
    }
    public static void initialize(){ParticleProviderRegistry.getInstance().register(dev.primitivesurvival.brewing.LiquorParticles.SPLASH,sprites->
        (color,w,x,y,z,vx,vy,vz,random)->new LiquorSplashParticle(w,x,y,z,sprites.get(random),color,vx,vy,vz));}
}
