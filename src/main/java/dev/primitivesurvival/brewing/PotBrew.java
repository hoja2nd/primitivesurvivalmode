package dev.primitivesurvival.brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Progress travels with the physical pot. Fermentation uses saved server game time. */
public record PotBrew(String stage,int mash,int ferment,long started,int mashTotal,int fermentTotal,long vinegarStarted,int vinegar,int vinegarTotal,int vinegarUses) {
    public PotBrew(String stage,int mash,int ferment,long started,int mashTotal,int fermentTotal){this(stage,mash,ferment,started,mashTotal,fermentTotal,-1,0,0,3);}
    public static final Codec<PotBrew> CODEC=RecordCodecBuilder.create(i->i.group(
        Codec.STRING.fieldOf("stage").forGetter(PotBrew::stage),Codec.intRange(0,30000).fieldOf("mash").forGetter(PotBrew::mash),
        Codec.intRange(0,30000).fieldOf("ferment").forGetter(PotBrew::ferment),Codec.LONG.fieldOf("started").forGetter(PotBrew::started),
        Codec.intRange(1,30000).fieldOf("mash_total").forGetter(PotBrew::mashTotal),Codec.intRange(1,30000).fieldOf("ferment_total").forGetter(PotBrew::fermentTotal),
        Codec.LONG.optionalFieldOf("vinegar_started",-1L).forGetter(PotBrew::vinegarStarted),Codec.intRange(0,300000).optionalFieldOf("vinegar",0).forGetter(PotBrew::vinegar),Codec.intRange(0,300000).optionalFieldOf("vinegar_total",0).forGetter(PotBrew::vinegarTotal),Codec.intRange(0,3).optionalFieldOf("vinegar_uses",3).forGetter(PotBrew::vinegarUses)).apply(i,PotBrew::new));
    public PotBrew with(String stage,int mash,int ferment,long started){return new PotBrew(stage,mash,ferment,started,mashTotal,fermentTotal,vinegarStarted,vinegar,vinegarTotal,vinegarUses);}
    public PotBrew sour(long start,int progress,int total){return new PotBrew(progress>=total?"vinegar":stage,mash,ferment,started,mashTotal,fermentTotal,start,progress,total,vinegarUses);}
    public PotBrew spendVinegar(){return new PotBrew(stage,mash,ferment,started,mashTotal,fermentTotal,vinegarStarted,vinegar,vinegarTotal,Math.max(0,vinegarUses-1));}
}
