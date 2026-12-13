package dev.primitivesurvival.client.appearance;

import com.mojang.blaze3d.platform.NativeImage;
import dev.primitivesurvival.appearance.*;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.*;

/** Render-thread-only bounded cache. Skins are composed once, never per frame. */
public final class AppearanceTextures {
    private static final LinkedHashMap<String,Identifier> CACHE=new LinkedHashMap<>(16,.75f,true);
    private static NativeImage layer(String name)throws IOException{
        var id=Identifier.parse("primitive_survival:textures/appearance/"+name+".png");
        try(var stream=Minecraft.getInstance().getResourceManager().open(id)){return NativeImage.read(stream);}
    }
    private static void apply(NativeImage result,String name,int[] palette)throws IOException{
        apply(result,name,palette,null);
    }
    private static void apply(NativeImage result,String name,int[] palette,int[] skin)throws IOException{
        try(var mask=layer(name)){
            if(mask.getWidth()!=64||mask.getHeight()!=64)throw new IOException("Appearance layers must be 64x64");
            for(int y=0;y<64;y++)for(int x=0;x<64;x++){
                int pixel=mask.getPixel(x,y);if((pixel>>>24)==0)continue;
                if(palette!=null){int shade=(pixel>>>16)&255;pixel=switch(shade){case 255->0xfff4f1df;case 32->Objects.requireNonNull(skin)[1];case 192->Objects.requireNonNull(skin)[3];case 48->palette[0];case 96->palette[1];case 160->palette[2];case 224->palette[3];default->throw new IOException("Unknown authored mask tone");};}
                result.setPixel(x,y,pixel);
            }
        }
    }
    public static NativeImage compose(AppearanceProfile profile){
        return compose(profile,false);
    }
    public static NativeImage compose(AppearanceProfile profile,boolean tribal){
        var image=new NativeImage(64,64,true);
        for(int y=0;y<64;y++)for(int x=0;x<64;x++)image.setPixel(x,y,0);
        try{
            apply(image,"skin",AppearanceCatalog.palette(0,profile.skin()));
            if(tribal)apply(image,"tribal_skin_detail",AppearanceCatalog.palette(0,profile.skin()));
            apply(image,"body_hair_"+AppearanceCatalog.id(5,profile.bodyHair()),AppearanceCatalog.palette(2,profile.hair()));
            apply(image,"clothing",null);
            apply(image,"hair_"+AppearanceCatalog.id(3,profile.hairstyle()),AppearanceCatalog.palette(2,profile.hair()));
            apply(image,"beard_"+AppearanceCatalog.id(4,profile.beard()),AppearanceCatalog.palette(2,profile.hair()));
            // Eyes always occupy Steve's fixed row, above facial hair. Only the
            // skin-colored eyelids and iris shading vary between eye presets.
            apply(image,"eyes_"+AppearanceCatalog.id(6,profile.eyeShape()),AppearanceCatalog.palette(1,profile.eyes()),AppearanceCatalog.palette(0,profile.skin()));
            return image;
        }catch(IOException|RuntimeException e){image.close();throw new IllegalStateException("Could not compose character skin",e);}
    }
    public static Identifier texture(AppearanceProfile profile){
        return texture(profile,"",true);
    }
    public static Identifier texture(AppearanceProfile profile,String culture){
        return texture(profile,culture,false);
    }
    public static Identifier texture(AppearanceProfile profile,String culture,boolean tribal){
        if(!dev.primitivesurvival.tribes.TribeData.CULTURES.contains(culture))culture="";
        String name=Arrays.toString(profile.values()).replaceAll("[^0-9]+","_")+culture+(tribal?"_tribal":"");
        var existing=CACHE.get(name);if(existing!=null)return existing;
        var id=Identifier.parse("primitive_survival:generated/appearance/"+name);
        var pixels=compose(profile,tribal);
        if(!culture.isEmpty()){
            var c=dev.primitivesurvival.tribes.TribeData.culture(culture);
            try(var mask=layer("clothing")){
                for(int y=0;y<64;y++)for(int x=0;x<64;x++)if((mask.getPixel(x,y)>>>24)!=0){
                    int old=mask.getPixel(x,y),light=(((old>>16)&255)+((old>>8)&255)+(old&255))/3;
                    boolean trim=(y==28||y==29)&&x>=16&&x<40||(y==21||y==22)&&x>=40||y==53&&x>=32&&x<48;
                    int base=trim?c.accent():c.color();float shade=.48F+light/340F;
                    pixels.setPixel(x,y,0xff000000|(Math.min(255,Math.round(((base>>16)&255)*shade))<<16)|(Math.min(255,Math.round(((base>>8)&255)*shade))<<8)|Math.min(255,Math.round((base&255)*shade)));
                }
            }catch(IOException e){pixels.close();throw new IllegalStateException(e);}
        }
        if(tribal)try(var detail=layer("tribal_cloth_detail");var cloth=layer("clothing")){
            for(int y=0;y<64;y++)for(int x=0;x<64;x++)if((detail.getPixel(x,y)>>>24)!=0&&(cloth.getPixel(x,y)>>>24)!=0){
                int old=pixels.getPixel(x,y),tone=(detail.getPixel(x,y)>>>16)&255;float shade=tone==48?.80F:tone==96?.90F:tone==160?1.08F:1.18F;
                pixels.setPixel(x,y,0xff000000|(Math.min(255,Math.round(((old>>16)&255)*shade))<<16)|(Math.min(255,Math.round(((old>>8)&255)*shade))<<8)|Math.min(255,Math.round((old&255)*shade)));
            }
        }catch(IOException e){pixels.close();throw new IllegalStateException(e);}
        Minecraft.getInstance().getTextureManager().register(id,new DynamicTexture(()->"Primitive character "+name,pixels));
        CACHE.put(name,id);
        if(CACHE.size()>128){var first=CACHE.entrySet().iterator();var evicted=first.next();first.remove();Minecraft.getInstance().getTextureManager().release(evicted.getValue());}
        return id;
    }
    public static PlayerSkin skin(AppearanceProfile profile,PlayerSkin original){
        var id=texture(profile);
        return new PlayerSkin(new ClientAsset.ResourceTexture(id,id),original.cape(),original.elytra(),PlayerModelType.WIDE,original.secure());
    }
    public static int cacheSize(){return CACHE.size();}
    public static void clear(){for(var id:CACHE.values())Minecraft.getInstance().getTextureManager().release(id);CACHE.clear();}
}
