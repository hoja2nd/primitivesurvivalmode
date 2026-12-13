package dev.primitivesurvival.brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Immutable recipe-time snapshot: later data-pack changes do not rewrite bottled medicine. */
public record HerbalDose(List<String> herbs, List<Effect> effects) {
    public record Effect(String id, int ticks, int amplifier) {
        public static final Codec<Effect> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.STRING.fieldOf("id").forGetter(Effect::id),Codec.intRange(1,72000).fieldOf("ticks").forGetter(Effect::ticks),
            Codec.intRange(0,3).fieldOf("amplifier").forGetter(Effect::amplifier)).apply(i,Effect::new));
    }
    public static final Codec<HerbalDose> CODEC=RecordCodecBuilder.create(i->i.group(
        Codec.STRING.listOf().fieldOf("herbs").forGetter(HerbalDose::herbs),
        Effect.CODEC.listOf().fieldOf("effects").forGetter(HerbalDose::effects)).apply(i,HerbalDose::new));
    public HerbalDose { herbs=List.copyOf(herbs); effects=List.copyOf(effects); }
}
