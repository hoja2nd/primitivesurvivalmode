package dev.primitivesurvival.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Use the torch's upright flame at the last solid wick texel of each 32px bottle. */
public record BottleFlame(boolean firstPerson,boolean soul) implements SpecialModelRenderer.Unbaked<Float> {
    private static final Identifier SOUL=Identifier.withDefaultNamespace("textures/particle/soul_fire_flame.png");
    public static final MapCodec<BottleFlame> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.BOOL.fieldOf("first_person").forGetter(BottleFlame::firstPerson),
        Codec.BOOL.fieldOf("soul").forGetter(BottleFlame::soul)).apply(i,BottleFlame::new));

    @Override public MapCodec<BottleFlame> type(){return CODEC;}
    @Override public HeldCandleFlame bake(SpecialModelRenderer.BakingContext context) {
        var tip=soul ? new Vector3f(23.5F/32,27.5F/32,.5F) : new Vector3f(24.5F/32,26.5F/32,.5F);
        // The wick sits higher than the torch cap. Keep the flame below the map in first person.
        float scale=firstPerson ? .65F : 1F;
        return new HeldCandleFlame(firstPerson,tip,HeldCandleFlame.WIDTH*scale,HeldCandleFlame.HEIGHT*scale,
            soul ? SOUL : HeldCandleFlame.TEXTURE,soul ? 0xff91cdff : 0xffff6960);
    }
}
