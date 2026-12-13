package dev.primitivesurvival.world;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class HighlandObsidianPlanTest {
    @Test void broadRockyHighlandsHaveSparseCoverageAcrossSeeds(){
        for(long seed:new long[]{42,2632026,-314159}){
            int marked=0,total=0;
            for(int x0=-480;x0<480;x0+=16)for(int z0=-480;z0<480;z0+=16){
                var patches=HighlandObsidianPlan.patches(seed,x0,z0,.7);
                assertEquals(patches,HighlandObsidianPlan.patches(seed,x0,z0,.7));
                for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++){
                    boolean covered=false;for(var p:patches)covered|=p.contains(x,z);
                    if(covered)marked++;total++;
                }
            }
            double fraction=marked/(double)total;
            System.out.printf("HIGHLAND_OBSIDIAN_PLAN seed=%d marked=%d total=%d fraction=%.5f%n",seed,marked,total,fraction);
            assertTrue(fraction>.02&&fraction<.04,"Coherent deposits cover only 2-4% before terrain eligibility filters");
        }
    }
    @Test void lensesCrossChunkBordersAndTaperWithoutChangingWithOrder(){
        boolean crossing=false;
        for(int x=-128;x<128;x+=16)for(int z=-128;z<128;z+=16)for(var p:HighlandObsidianPlan.patches(42,x,z,.7)){
            assertEquals(3,HighlandObsidianPlan.depth(p,p.x(),p.z(),3));
            assertEquals(1,HighlandObsidianPlan.depth(p,p.x()+p.radiusX(),p.z(),3));
            assertFalse(p.contains(p.x()+p.radiusX()+1,p.z()));
            if(p.intersects(x+16,z)){assertTrue(HighlandObsidianPlan.patches(42,x+16,z,.7).contains(p));crossing=true;}
        }
        assertTrue(crossing,"Deposits are not clipped at chunk boundaries");
        assertTrue(HighlandObsidianPlan.patches(42,0,0,0).isEmpty(),"Chance zero disables generation");
    }
    @Test void lowlandsSoftSlopesAndNonMountainTerrainAreExcluded(){
        assertFalse(HighlandObsidianPlan.eligible(127,1,true,128,.55));
        assertFalse(HighlandObsidianPlan.eligible(180,.54,true,128,.55));
        assertFalse(HighlandObsidianPlan.eligible(180,1,false,128,.55));
        assertTrue(HighlandObsidianPlan.eligible(128,.56,true,128,.55));
    }
}
