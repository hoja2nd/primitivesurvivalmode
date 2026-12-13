package dev.primitivesurvival.painting;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public final class PaintColourTest {
    @Test void subtractiveMixIsDarkerThanArithmeticLightMix(){var a=PaintColour.base(0xff0000);var b=PaintColour.base(0x0000ff);var mixed=PaintColour.mix(List.of(a,b));assertEquals(128,mixed.remaining());assertTrue((mixed.rgb()>>16&255)<128&&(mixed.rgb()&255)<128);}
    @Test void allInputPermutationsProduceIdenticalSavedComponents(){var values=new ArrayList<>(List.of(PaintColour.base(0x244ab3),PaintColour.base(0xe7c533).withRemaining(13),PaintColour.base(0xe7e2ce)));var expected=PaintColour.mix(values);for(int i=0;i<100;i++){Collections.shuffle(values,new Random(i));assertEquals(expected,PaintColour.mix(values));}}
    @Test void RepeatedMixingKeepsPigmentRatiosInsteadOfAveragingRoundedRgb(){var a=PaintColour.base(0x244ab3);var b=PaintColour.base(0xe7c533);var c=PaintColour.base(0xe7e2ce);assertEquals(PaintColour.mix(List.of(a,b,c)).rgb(),PaintColour.mix(List.of(PaintColour.mix(List.of(a,b)),c)).rgb());}
    @Test void PartiallyUsedPaintContributesOnlyItsRemainingPigment(){var a=PaintColour.base(0x244ab3);var b=PaintColour.base(0xe7c533);var mix=PaintColour.mix(List.of(a.withRemaining(1),b));assertEquals(65,mix.remaining());assertTrue(Math.abs((mix.rgb()>>8&255)-(b.rgb()>>8&255))<10);}
    @Test void AFullUnitContributesExactly64PixelsAndCapacityCannotOverflow(){assertEquals(64,PaintColour.base(0x123456).remaining());assertThrows(IllegalArgumentException.class,()->PaintColour.mix(List.of(PaintColour.base(0x123456).withRemaining(PaintColour.MAX),PaintColour.base(0x123456))));}
}
