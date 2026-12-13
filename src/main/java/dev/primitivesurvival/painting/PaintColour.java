package dev.primitivesurvival.painting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Optical density survives repeated mixing, so a regrouped recipe gives the same colour. */
public record PaintColour(int rgb,int remaining,double red,double green,double blue) {
    public static final int MAX=4096;
    public static final Codec<PaintColour> CODEC=RecordCodecBuilder.create(i->i.group(
        Codec.intRange(0,0xffffff).fieldOf("rgb").forGetter(PaintColour::rgb),
        Codec.intRange(1,MAX).fieldOf("remaining").forGetter(PaintColour::remaining),
        Codec.doubleRange(0,16).fieldOf("red_density").forGetter(PaintColour::red),
        Codec.doubleRange(0,16).fieldOf("green_density").forGetter(PaintColour::green),
        Codec.doubleRange(0,16).fieldOf("blue_density").forGetter(PaintColour::blue)).apply(i,PaintColour::new));
    private static double density(int channel){double s=channel/255.0;return -Math.log(Math.max(.0001,s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4)));}
    private static int channel(double density){double s=Math.exp(-density);return (int)Math.clamp(Math.round(255*(s<=.0031308?s*12.92:1.055*Math.pow(s,1/2.4)-.055)),0,255);}
    public static PaintColour base(int rgb){return new PaintColour(rgb,64,density(rgb>>16&255),density(rgb>>8&255),density(rgb&255));}
    public PaintColour withRemaining(int n){return new PaintColour(rgb,n,red,green,blue);}
    public static PaintColour mix(List<PaintColour> paints){
        int total=paints.stream().mapToInt(PaintColour::remaining).sum();if(paints.size()<2||total>MAX)throw new IllegalArgumentException("Paint mixture capacity");
        // Sort before summing to make slot permutations bit-for-bit identical.
        var sorted=paints.stream().sorted(java.util.Comparator.comparingInt(PaintColour::rgb).thenComparingInt(PaintColour::remaining).thenComparingDouble(PaintColour::red).thenComparingDouble(PaintColour::green).thenComparingDouble(PaintColour::blue)).toList();
        double r=0,g=0,b=0;for(var p:sorted){r+=p.red*p.remaining;g+=p.green*p.remaining;b+=p.blue*p.remaining;}r/=total;g/=total;b/=total;
        return new PaintColour(channel(r)<<16|channel(g)<<8|channel(b),total,r,g,b);
    }
}
