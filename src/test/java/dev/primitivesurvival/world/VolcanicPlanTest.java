package dev.primitivesurvival.world;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public final class VolcanicPlanTest {
    @Test void seededProvincesAreRareActiveAndMountainEligibilityIsSeparate(){
        var config=VolcanicPlan.Settings.DEFAULT;
        for(long seed:new long[]{2632026,42,-314159,0,987654321}){
            int dormant=0,active=0,none=0;
            for(int x=-40;x<40;x++)for(int z=-40;z<40;z++){
                var a=VolcanicPlan.zone(seed,x*768+384,z*768+384,config);assertEquals(a,VolcanicPlan.zone(seed,x*768+384,z*768+384,config));
                assertEquals(VolcanicPlan.Type.NONE,VolcanicPlan.eligible(a,70,1,config));assertEquals(VolcanicPlan.Type.NONE,VolcanicPlan.eligible(a,160,.1,config));
                switch(a.type()){case DORMANT->dormant++;case ACTIVE->active++;case NONE->none++;}
            }
            System.out.printf("VOLCANIC_REGIONS seed=%d dormant=%d active=%d ordinary=%d%n",seed,dormant,active,none);
            assertTrue(active>50&&dormant>active*3&&none>dormant+active);
        }
    }
    @Test void dormantNeverHasLavaAndDecorationDensityCanBeDisabled(){
        int dormantGeysers=0,lava=0,geyser=0,sulfur=0;
        for(int x=-50;x<50;x++)for(int z=-50;z<50;z++){
            String dormant=VolcanicPlan.ornament(42,x,z,VolcanicPlan.Type.DORMANT);assertNotEquals("lava",dormant);if(dormant.equals("geyser"))dormantGeysers++;
            switch(VolcanicPlan.ornament(42,x,z,VolcanicPlan.Type.ACTIVE)){case "lava"->lava++;case "geyser"->geyser++;case "sulfur"->sulfur++;}
            assertFalse(VolcanicPlan.decorate(42,x,z,VolcanicPlan.Type.ACTIVE,new VolcanicPlan.Settings(.3,.06,0,0,110,.55)));
        }
        assertTrue(dormantGeysers<300);assertTrue(lava>3000&&geyser>2000&&sulfur>3000);
    }
    @Test void configurationRejectsInvalidProbabilities(){
        assertThrows(IllegalArgumentException.class,()->new VolcanicPlan.Settings(.8,.5,.1,.2,110,.55));
        assertThrows(IllegalArgumentException.class,()->new VolcanicPlan.Settings(Double.NaN,.1,.1,.2,110,.55));
    }
}
