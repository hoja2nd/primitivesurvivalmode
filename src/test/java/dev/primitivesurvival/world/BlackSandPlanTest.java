package dev.primitivesurvival.world;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BlackSandPlanTest {
    private static boolean selected(long seed,int x,int z,int height){return BlackSandPlan.selected(seed,x,z,height,63,3,2,4);}
    @Test void irregularRibbonsKeepThePreviousSparseFrequencyOnCoastAndSeafloor(){
        for(long seed:new long[]{42,2632026,-314159})for(int height:new int[]{63,45}){
            int count=0;for(int x=-256;x<256;x++)for(int z=-256;z<256;z++)if(selected(seed,x,z,height))count++;
            double fraction=count/(512.0*512);assertTrue(fraction>.025&&fraction<.055,"Coast/seafloor still have a small candidate fraction: "+seed+" "+height+" "+fraction);
        }
    }
    @Test void curvedShorelineContinuationIsStrongerThanCrossShoreContinuation(){
        int count=0,along=0,across=0;
        for(int x=-256;x<256;x++)for(int z=-256;z<256;z++)if(selected(42,x,z,height(x,z))){count++;int dx=(int)Math.round(coast(z+4)-coast(z));if(selected(42,x+dx,z+4,height(x+dx,z+4)))along++;if(selected(42,x+4,z,height(x+4,z)))across++;}
        assertTrue(count>1000);assertTrue(along/(double)count>.4&&along>across+count*.3,"Broken ribbons should run along the curved coast, not form terrain-independent round blobs: "+along+" / "+across);
    }
    private static double coast(int z){return 24*Math.sin(z/64.0)+9*Math.sin(z/23.0);}
    private static int height(int x,int z){return (int)Math.floor(63-(x-coast(z))*.35);}
    @Test void chunkClippingIsConservativeAndReverseGenerationHasNoBoundaryReset(){
        boolean crosses=false;
        for(int x0=-128;x0<128;x0+=16)for(int z0=-128;z0<128;z0+=16){boolean any=BlackSandPlan.anyRegion(42,x0,z0,3);for(int dx=15;dx>=0;dx--)for(int dz=15;dz>=0;dz--){int x=x0+dx,z=z0+dz;boolean a=selected(42,x,z,height(x,z));if(a)assertTrue(any,"Chunk culling cannot lose a ribbon");assertEquals(a,selected(42,x,z,height(x,z)));if(dx==15&&a&&selected(42,x+1,z,height(x+1,z)))crosses=true;}}
        assertTrue(crosses,"Ribbons continue through real positive and negative chunk boundaries");
    }
}
