package dev.primitivesurvival.world;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public final class MineralDepositsTest {
    private static List<GeologyPlan.Ore> rules() throws Exception {
        return SurfaceDepositsTest.rules("resources");
    }
    @Test void depositsUseSpecificRealisticHostsAndGemsHaveSmallerVeins() throws Exception {
        var rows=rules();assertEquals(10,rows.size());
        for(var row:rows){
            Set<Integer> accepted=new HashSet<>();for(int rock=0;rock<10;rock++)if(GeologyPlan.oreHost(row.id(),rock))accepted.add(rock);
            assertFalse(accepted.isEmpty());assertFalse(accepted.contains(GeologyPlan.STONE));assertFalse(accepted.contains(GeologyPlan.OBSIDIAN));
            if(row.id().matches(".*(ruby|sapphire|garnet|opal)_ore")){
                double budget=row.attempts()*row.length()*row.radius()*row.radius()/(double)row.rarity();
                var tin=rows.stream().filter(r->r.id().endsWith("cassiterite_ore")).findFirst().orElseThrow();
                double tinBudget=tin.attempts()*tin.length()*tin.radius()*tin.radius()/(double)tin.rarity();
                assertTrue(budget<=tinBudget/2,"More accessible gems still have at most 1/2 of the cassiterite candidate volume");
                assertTrue(budget>=3072,"Follow-up balance makes rare gems reachable as multi-block veins above Y -40");
            }
        }
        assertTrue(GeologyPlan.oreHost("primitive_survival:cassiterite_ore",GeologyPlan.GRANITE));
        assertTrue(GeologyPlan.oreHost("primitive_survival:galena_ore",GeologyPlan.LIMESTONE));
        assertTrue(GeologyPlan.oreHost("primitive_survival:sphalerite_ore",GeologyPlan.LIMESTONE));
        assertTrue(GeologyPlan.oreHost("primitive_survival:sapphire_ore",GeologyPlan.BASALT));
        assertTrue(GeologyPlan.oreHost("primitive_survival:opal_ore",GeologyPlan.SANDSTONE));
    }
    @Test void evaporitesAndFineSandstoneAreFlatBedsRatherThanRoundOreTubes(){
        for(String id:List.of("halite_ore","fine_sandstone")){
            var bed=new GeologyPlan.Vein("primitive_survival:"+id,-30,20,0,30,20,0,4);
            for(int x=-30;x<=30;x++)assertTrue(bed.contains(x,20,0));
            assertTrue(bed.contains(0,20,4));assertFalse(bed.contains(0,21,0));assertFalse(bed.contains(0,19,0));
        }
    }
    @Test void everyAddedDepositHasReachableSeededHostIntersections() throws Exception {
        var rows=rules();
        for(long seed:new long[]{42,2632026,-314159}){
            var found=new HashSet<String>();
            search:for(int x=-4096;x<=4096;x+=128)for(int z=-4096;z<=4096;z+=128){
                for(var vein:GeologyPlan.regionDeposits(seed,Math.floorDiv(x,128),Math.floorDiv(z,128),rows,0)){
                    if(found.contains(vein.id()))continue;
                    for(int i=0;i<=16;i++){
                        double t=i/16.0;int px=(int)Math.round(vein.ax()+(vein.bx()-vein.ax())*t),py=(int)Math.round(vein.ay()+(vein.by()-vein.ay())*t),pz=(int)Math.round(vein.az()+(vein.bz()-vein.az())*t);
                        if(vein.contains(px,py,pz)&&GeologyPlan.oreHost(vein.id(),GeologyPlan.column(seed,px,pz).at(py))){found.add(vein.id());break;}
                    }
                }
                if(found.size()==10)break search;
            }
            assertEquals(10,found.size(),"All deposits are reachable in their actual seeded geology, seed="+seed+" found="+found);
        }
    }
}
