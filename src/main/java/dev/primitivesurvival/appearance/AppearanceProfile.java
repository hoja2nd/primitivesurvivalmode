package dev.primitivesurvival.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Small immutable selections, never a client-supplied texture or another player's identity. */
public record AppearanceProfile(int skin,int eyes,int hair,int hairstyle,int beard,int bodyHair,int eyeShape) {
    // Retain both legacy codec fields, but normalize old saves and every network edit.
    public AppearanceProfile { bodyHair=0; eyeShape=0; }
    public static final AppearanceProfile DEFAULT=new AppearanceProfile(2,1,1,1,0,0,0);
    public static final Codec<AppearanceProfile> CODEC=RecordCodecBuilder.create(i->i.group(
        Codec.INT.fieldOf("skin").forGetter(AppearanceProfile::skin),Codec.INT.fieldOf("eyes").forGetter(AppearanceProfile::eyes),
        Codec.INT.fieldOf("hair").forGetter(AppearanceProfile::hair),Codec.INT.fieldOf("hairstyle").forGetter(AppearanceProfile::hairstyle),
        Codec.INT.fieldOf("beard").forGetter(AppearanceProfile::beard),Codec.INT.optionalFieldOf("body_hair",0).forGetter(AppearanceProfile::bodyHair),
        Codec.INT.optionalFieldOf("eye_shape",0).forGetter(AppearanceProfile::eyeShape)).apply(i,AppearanceProfile::new));
    public static final StreamCodec<RegistryFriendlyByteBuf,AppearanceProfile> STREAM=StreamCodec.of((b,p)->{for(int n:p.values())b.writeVarInt(n);},b->new AppearanceProfile(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()));
    public int[] values(){return new int[]{skin,eyes,hair,hairstyle,beard,bodyHair,eyeShape};}
    public int value(int field){return values()[field];}
    public AppearanceProfile with(int field,int value){var v=values();v[field]=value;return new AppearanceProfile(v[0],v[1],v[2],v[3],v[4],v[5],v[6]);}
}
