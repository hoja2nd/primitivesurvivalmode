package dev.primitivesurvival.world;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SurfaceMetal2818Test {
    @Test void roughShapesVaryWithoutChangingExposureOrDepthBudgets(){
        for(String id:List.of("minecraft:copper_ore","primitive_survival:hematite_ore")){var masks=new HashSet<Long>();int asym=0;
            for(int seed=0;seed<256;seed++){var p=new GeologyPlan.Outcrop(id,17,-33,2,4,GeologyPlan.hash(seed,17,0,-33));int area=0,volume=0;boolean symmetric=true;for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){boolean yes=p.contains(17+x,-33+z);if(yes){area++;volume+=p.depthAt(17+x,-33+z);}if(yes!=p.contains(17-x,-33+z)||yes!=p.contains(17+x,-33-z))symmetric=false;}assertEquals(13,area);assertEquals(40,volume);assertTrue(p.contains(17,-33));assertFalse(p.contains(20,-33));masks.add(p.footprint());if(!symmetric)asym++;}
            assertTrue(masks.size()>80,"No repeated fixed disk or cross");assertTrue(asym>230,"Nearly all patches have asymmetric boundaries");
        }
    }
    @Test void periodicCopiesAndAdjacentChunkQueriesAgree(){
        var rule=new GeologyPlan.Ore("minecraft:copper_ore",-16,90,8,128,4,1,128,4,4,2,4);
        for(long seed:new long[]{42,2632026,-314159})for(int z=-512;z<=512;z+=16){var a=GeologyPlan.outcrops(seed,-4096,z,List.of(rule),8192);var b=GeologyPlan.outcrops(seed,4096,z,List.of(rule),8192);assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++){var p=a.get(i);var q=b.get(i);assertEquals(p.footprint(),q.footprint());for(int x=-2;x<=2;x++)for(int dz=-2;dz<=2;dz++)assertEquals(p.contains(p.x()+x,p.z()+dz),q.contains(q.x()+x,q.z()+dz));}}
    }
    @Test void allOtherSurfaceSpeciesRetainTheirExactCircularAndDepthRules(){
        for(String id:List.of("primitive_survival:halite_ore","primitive_survival:fine_sandstone","primitive_survival:cassiterite_ore","minecraft:gold_ore","minecraft:emerald_ore"))for(int radius=1;radius<=3;radius++){var p=new GeologyPlan.Outcrop(id,33,-7,radius,6);for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){assertEquals(x*x+z*z<=radius*radius,p.contains(33+x,-7+z));assertEquals(Math.max(1,6-(x*x+z*z)/radius),p.depthAt(33+x,-7+z));}}
    }
}
