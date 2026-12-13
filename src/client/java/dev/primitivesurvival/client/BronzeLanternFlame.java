package dev.primitivesurvival.client;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.joml.Vector3f;
public final class BronzeLanternFlame {
    public static Vector3f root(){return new Vector3f(.5F,4.2F/16,.5F);}
    public static final float WIDTH=.4F,HEIGHT=.6F;
    public record Unbaked(boolean firstPerson) implements SpecialModelRenderer.Unbaked<Float> {
        public static final MapCodec<Unbaked> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.BOOL.optionalFieldOf("first_person",false).forGetter(Unbaked::firstPerson)).apply(i,Unbaked::new));
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public HeldCandleFlame bake(SpecialModelRenderer.BakingContext context){return new HeldCandleFlame(firstPerson,root(),WIDTH,HEIGHT);}
    }
}
