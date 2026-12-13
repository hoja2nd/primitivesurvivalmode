package dev.primitivesurvival.world;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class OrePocketPlanTest {
    @Test void visibleCandidatesWinAndConnectedGemPairsNeverExceedTwo(){
        var all=new ArrayList<OrePocketPlan.Point>();
        for(int x=1;x<16;x++)for(int y=1;y<16;y++)for(int z=1;z<16;z++)all.add(new OrePocketPlan.Point(x,y,z,z==15));
        for(long seed:new long[]{42,2632026,-314159}){
            var pair=OrePocketPlan.select(all,2,seed);assertEquals(2,pair.size());assertTrue(pair.getFirst().exposed());
            var a=pair.getFirst();var b=pair.getLast();assertEquals(1,Math.abs(a.x()-b.x())+Math.abs(a.y()-b.y())+Math.abs(a.z()-b.z()));
            Collections.reverse(all);assertEquals(pair,OrePocketPlan.select(all,2,seed));
            assertEquals(8,OrePocketPlan.select(all,8,seed).size());
        }
    }
    @Test void positiveAndNegativeCellBordersRemainEligibleAndNeverInventCandidates(){
        var p=new OrePocketPlan.Point(-1,-1,-1,true);var far=new OrePocketPlan.Point(-15,-15,-15,false);
        assertEquals(List.of(p),OrePocketPlan.select(List.of(p,far),2,42));
        var border=new OrePocketPlan.Point(0,16,-16,true);assertEquals(List.of(border),OrePocketPlan.select(List.of(border),2,42));
        assertTrue(OrePocketPlan.select(List.of(),2,42).isEmpty());
    }
    @Test void legacyEarthRepeatUsesIdenticalPocketCoordinatesAndNormalRemainsUnchanged(){
        var a=new ArrayList<OrePocketPlan.Point>();for(int x=-4100;x<-4084;x++)for(int y=1;y<7;y++)a.add(new OrePocketPlan.Point(x,y,17,y==6));
        var b=a.stream().map(p->new OrePocketPlan.Point(p.x()+8192,p.y(),p.z(),p.exposed())).toList();
        var expected=OrePocketPlan.select(a,2,42,8192).stream().map(p->new OrePocketPlan.Point(p.x()+8192,p.y(),p.z(),p.exposed())).toList();
        assertEquals(expected,OrePocketPlan.select(b,2,42,8192));assertEquals(OrePocketPlan.select(a,2,42),OrePocketPlan.select(a,2,42,0));
    }
}
