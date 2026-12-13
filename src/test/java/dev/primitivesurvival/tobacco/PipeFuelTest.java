package dev.primitivesurvival.tobacco;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PipeFuelTest {
    @Test void cigarHasExactlyDoubleTotalFuelWithoutExtendingTheInhaleCap(){var f=new PipeFuel(PipeFuel.MAX_FUEL,true,0);assertEquals(24000,f.units());assertEquals(1,f.remaining(23999));assertEquals(0,f.remaining(24000));for(int t=1;t<=400;t++)f=f.advance(t,10);assertEquals(19600,f.units());assertEquals(200,PipeFuel.MAX_INHALE);}
    @Test void exhalationIsProportionalAndBounded(){assertEquals(0,PipeFuel.exhaleTicks(0));assertEquals(20,PipeFuel.exhaleTicks(40));assertEquals(50,PipeFuel.exhaleTicks(100));assertEquals(100,PipeFuel.exhaleTicks(200));assertEquals(100,PipeFuel.exhaleTicks(300));}
    @Test void naturalAndInhaledQuantaAreIndependentAndExact(){var f=new PipeFuel(12000,true,0);assertEquals(1,f.remaining(11999));assertEquals(0,f.remaining(12000));for(int t=1;t<=200;t++)f=f.advance(t,10);assertEquals(9800,f.units());assertEquals(9800,f.advance(200,0).units());assertEquals(9799,f.advance(201,0).units());}
    @Test void unlitFuelIsStableAndClockCannotRunBackwards(){var f=new PipeFuel(12000,false,100);assertEquals(12000,f.remaining(Long.MAX_VALUE));assertEquals(12000,new PipeFuel(12000,true,100).remaining(0));assertFalse(new PipeFuel(0,true,1).lit());assertEquals(0,f.advance(200,20000).units());}
    @Test void effectsFollowActualSessionTicks(){assertEquals(120,PipeFuel.effectTicks(40));assertEquals(300,PipeFuel.effectTicks(100));assertEquals(600,PipeFuel.effectTicks(200));assertEquals(600,PipeFuel.effectTicks(201));assertEquals(0,PipeFuel.effectTicks(-1));}
}
