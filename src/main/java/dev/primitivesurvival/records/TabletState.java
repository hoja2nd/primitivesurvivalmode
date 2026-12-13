package dev.primitivesurvival.records;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
/** First accepted writing starts the game-time deadline. Editing never resets it. */
public record TabletState(long started,int dryingTicks,boolean fired,boolean glyphs) {
    public static final TabletState EMPTY=new TabletState(-1,2400,false,false);
    public static final Codec<TabletState> CODEC=RecordCodecBuilder.create(i->i.group(Codec.LONG.optionalFieldOf("started",-1L).forGetter(TabletState::started),Codec.intRange(1,72000).optionalFieldOf("drying_ticks",2400).forGetter(TabletState::dryingTicks),Codec.BOOL.optionalFieldOf("fired",false).forGetter(TabletState::fired),Codec.BOOL.optionalFieldOf("glyphs",false).forGetter(TabletState::glyphs)).apply(i,TabletState::new));
}
