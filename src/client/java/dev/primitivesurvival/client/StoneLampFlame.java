package dev.primitivesurvival.client;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.primitivesurvival.fire.Lanterns;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.joml.Vector3f;
public final class StoneLampFlame {
    public static Vector3f root(){return new Vector3f(Lanterns.STONE_WICK_X,Lanterns.STONE_WICK_Y,Lanterns.STONE_WICK_Z);}
    public static final float WIDTH=.5F,HEIGHT=.6F;
    public record Unbaked(boolean firstPerson) implements SpecialModelRenderer.Unbaked<Float> {
        public static final MapCodec<Unbaked> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.BOOL.optionalFieldOf("first_person",false).forGetter(Unbaked::firstPerson)).apply(i,Unbaked::new));
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public HeldCandleFlame bake(SpecialModelRenderer.BakingContext context){return new HeldCandleFlame(firstPerson,root(),WIDTH,HEIGHT);}
    }
}
