package dev.primitivesurvival.tobacco;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Integer quanta: one natural quantum and ten additional inhalation quanta per tick. */
public record PipeFuel(int units,boolean lit,long tick) {
    public static final int FULL=12000,MAX_FUEL=FULL*2,MAX_INHALE=200;
    public static final PipeFuel EMPTY=new PipeFuel(0,false,0);
    public static final Codec<PipeFuel> CODEC=RecordCodecBuilder.create(i->i.group(
        Codec.intRange(0,MAX_FUEL).fieldOf("units").forGetter(PipeFuel::units),
        Codec.BOOL.fieldOf("lit").forGetter(PipeFuel::lit),
        Codec.LONG.fieldOf("tick").forGetter(PipeFuel::tick)).apply(i,PipeFuel::new));
    public PipeFuel {units=Math.clamp(units,0,MAX_FUEL);lit=lit&&units>0;}
    public int remaining(long now){return lit?(int)Math.max(0,units-Math.clamp(now-tick,0,MAX_FUEL)):units;}
    public PipeFuel advance(long now,int extra){int left=Math.max(0,remaining(now)-Math.max(0,extra));return new PipeFuel(left,lit&&left>0,now);}
    public static int effectTicks(int inhaled){return Math.clamp(inhaled,0,MAX_INHALE)*3;}
    public static int exhaleTicks(int inhaled){return (Math.clamp(inhaled,0,MAX_INHALE)+1)/2;}
}
