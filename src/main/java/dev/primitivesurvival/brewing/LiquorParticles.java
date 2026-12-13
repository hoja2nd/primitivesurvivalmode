package dev.primitivesurvival.brewing;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public final class LiquorParticles {
    public static final ParticleType<ColorParticleOption> SPLASH=Registry.register(BuiltInRegistries.PARTICLE_TYPE,Identifier.parse("primitive_survival:liquor_splash"),new ParticleType<ColorParticleOption>(false){
        @Override public MapCodec<ColorParticleOption> codec(){return ColorParticleOption.codec(this);}
        @Override public StreamCodec<? super RegistryFriendlyByteBuf,ColorParticleOption> streamCodec(){return ColorParticleOption.streamCodec(this);}
    });
    public static void initialize(){}
}
