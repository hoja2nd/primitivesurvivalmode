package dev.primitivesurvival.world;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public final class GeologyPlanTest {
    private final List<GeologyPlan.Ore> rules = List.of(new GeologyPlan.Ore("iron", -30,50,4,144,3,1));
    @Test void redstoneUsesOnlyStoneBeds() {
        for(int rock=0;rock<=GeologyPlan.STONE;rock++) {
            assertEquals(rock==GeologyPlan.STONE,GeologyPlan.oreHost("minecraft:redstone_ore",rock));
            assertFalse(GeologyPlan.oreHost("minecraft:deepslate_redstone_ore",rock));
        }
    }
    @Test void veinPlannerIsRepeatableAndCrossesChunkBoundaries() {
        boolean crossed = false;
        for(int x = -128; x <= 128; x += 16) for(int z = -128; z <= 128; z += 16) {
            var a = GeologyPlan.veins(2632026,x,z,rules);
            assertEquals(a,GeologyPlan.veins(2632026,x,z,rules));
            for(var v : a) if(v.intersects(x+16,z)) { assertTrue(GeologyPlan.veins(2632026,x+16,z,rules).contains(v)); crossed = true; }
        }
        assertTrue(crossed);
    }
    @Test void layersAndRegionsAreSeededAndBoundedAtNegativeCoordinates() {
        var types = new HashSet<Integer>();
        for(int x = -4096; x < 4096; x += 32) for(int z=-4096;z<4096;z+=64) for(int y = -56; y < 120; y += 4) {
            int type = GeologyPlan.rock(2632026,x,y,z,10); assertTrue(type >= 0 && type < 10); types.add(type);
        }
        assertEquals(10,types.size());
        assertNotEquals(GeologyPlan.veins(1,0,0,rules),GeologyPlan.veins(2,0,0,rules));
    }
    @Test void veinContainsContinuousSolidTube() {
        var v = new GeologyPlan.Vein("iron",-32,10,0,32,10,0,3);
        for(int x = -32; x <= 32; x++) assertTrue(v.contains(x,10,0));
        assertFalse(v.contains(0,14,0)); assertTrue(v.contains(0,13,0));
    }
    @Test void ordinaryStoneDominatesAcrossSeedsAndContactsHaveCoherentHosts(){
        long started=System.nanoTime();
        for(long seed:new long[]{2632026,42,-314159,0,987654321}){
            int[] counts=new int[10];int total=0,limestoneChert=0;
            for(int x=-2048;x<2048;x+=32)for(int z=-2048;z<2048;z+=32){var column=GeologyPlan.column(seed,x,z);
                for(int y=-56;y<120;y+=4){int rock=column.at(y);counts[rock]++;total++;
                    if(rock==GeologyPlan.CHERT){assertTrue(column.at(y-4)==GeologyPlan.LIMESTONE||column.at(y+4)==GeologyPlan.LIMESTONE,"Chert stays within limestone beds");limestoneChert++;}
                }
            }
            double stone=counts[GeologyPlan.STONE]/(double)total;
            System.out.printf("GEOLOGY_DISTRIBUTION seed=%d stone=%.4f counts=%s%n",seed,stone,Arrays.toString(counts));
            assertTrue(stone>.50&&stone<.88,"Ordinary stone remains dominant filler: "+stone);assertTrue(limestoneChert>0);
            for(int count:counts)assertTrue(count>0,"All geological materials occur across a broad sampled region");
        }
        System.out.printf("GEOLOGY_PLANNER_MILLIS %.2f%n",(System.nanoTime()-started)/1_000_000.0);
    }
    @Test void chunkBordersAreNoMoreAbruptThanInteriorAndBedsAreLayered(){
        for(long seed:new long[]{2632026,42,-314159}){
            int border=0,interior=0,bn=0,in=0,vertical=0;
            for(int z=-256;z<=256;z+=16){var previous=GeologyPlan.column(seed,-257,z);
                for(int x=-256;x<=256;x++){var current=GeologyPlan.column(seed,x,z);
                    for(int y=-48;y<=96;y+=4){boolean changed=previous.at(y)!=current.at(y);if(Math.floorMod(x,16)==0){bn++;if(changed)border++;}else{in++;if(changed)interior++;}if(current.at(y)!=current.at(y+1))vertical++;}
                    previous=current;
                }
            }
            double b=border/(double)bn,i=interior/(double)in;
            System.out.printf("GEOLOGY_SEAMS seed=%d border=%.5f interior=%.5f vertical=%.5f%n",seed,b,i,vertical/(double)(bn+in));
            assertTrue(b<i*1.5+.003,"No forced chunk border changes");assertTrue(vertical/(double)(bn+in)>i,"Strata vary more vertically than horizontally");
        }
    }
    @Test void earthNoiseRocksAndOreVeinsRepeatExactlyAcrossThePacific(){
        int width=32768;
        for(long seed:new long[]{2632026,42,-314159})for(int z=-2048;z<=2048;z+=128){
            for(int scale:new int[]{13,32,53,96,192,384,512,640}){
                assertEquals(GeologyPlan.periodicNoise(seed,-width/2,z,scale,width),GeologyPlan.periodicNoise(seed,width/2,z,scale,width),1e-12);
                double a=GeologyPlan.periodicNoise(seed,-width/2+.001,z,scale,width),b=GeologyPlan.periodicNoise(seed,width/2-.001,z,scale,width);
                assertTrue(Math.abs(a-b)<.0002,"Noise has no seam jump");
            }
            for(int x=-width/2-32;x<-width/2+32;x+=7){
                var a=GeologyPlan.column(seed,x,z,VolcanicPlan.Settings.DEFAULT,width,false);
                var b=GeologyPlan.column(seed,x+width,z,VolcanicPlan.Settings.DEFAULT,width,false);
                for(int y=-59;y<160;y++)assertEquals(a.at(y),b.at(y));
            }
            var ore=new GeologyPlan.Ore("minecraft:copper_ore",-40,60,4,80,3,1);
            var a=GeologyPlan.veins(seed,-width/2,z,List.of(ore),width);
            var b=GeologyPlan.veins(seed,width/2,z,List.of(ore),width);
            assertEquals(a.size(),b.size());
            for(int i=0;i<a.size();i++){assertEquals(a.get(i).ax()+width,b.get(i).ax(),1e-8);assertEquals(a.get(i).az(),b.get(i).az(),1e-8);}
        }
    }
    @Test void ironAndCopperHaveDifferentGeologicalHosts(){
        assertTrue(GeologyPlan.oreHost("primitive_survival:hematite_ore",GeologyPlan.SHALE));assertFalse(GeologyPlan.oreHost("primitive_survival:hematite_ore",GeologyPlan.GRANITE));
        assertTrue(GeologyPlan.oreHost("minecraft:copper_ore",GeologyPlan.BASALT));assertFalse(GeologyPlan.oreHost("minecraft:copper_ore",GeologyPlan.LIMESTONE));
        for(int host=0;host<10;host++)assertFalse(GeologyPlan.oreHost("primitive_survival:copper_vein",host));
    }
    @Test void strataReachEveryCaveDepthRangeAndGraniteCanWeatherAtTheSurface(){
        for(long seed:new long[]{2632026,42,-314159}){
            int surfaceGranite=0,total=0;
            for(int x=-2048;x<2048;x+=32)for(int z=-2048;z<2048;z+=32){
                var column=GeologyPlan.column(seed,x,z);int varied=0;
                for(int y=-48;y<=16;y++)if(column.at(y)!=GeologyPlan.STONE)varied++;
                assertTrue(varied>0,"A complete cave-depth section includes continuous geological layers");
                if(column.at(64)==GeologyPlan.GRANITE)surfaceGranite++;total++;
            }
            double fraction=surfaceGranite/(double)total;
            System.out.printf("GRANITE_SURFACE seed=%d fraction=%.5f%n",seed,fraction);
            assertTrue(fraction>.02&&fraction<.30,"Shallow granite intrusions are available without replacing most bedrock");
        }
    }
}
