package dev.primitivesurvival.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Sparse coherent lenses in global coordinates, independent of chunk order and terrain noise. */
public final class HighlandObsidianPlan {
    public static final int CELL=48;
    public record Patch(int x,int z,int radiusX,int radiusZ) {
        public double distance(int px,int pz){double dx=(px-x)/(double)radiusX,dz=(pz-z)/(double)radiusZ;return dx*dx+dz*dz;}
        public boolean contains(int px,int pz){return distance(px,pz)<=1;}
        public boolean intersects(int x0,int z0){return x+radiusX>=x0&&x-radiusX<=x0+15&&z+radiusZ>=z0&&z-radiusZ<=z0+15;}
    }
    public static List<Patch> patches(long seed,int x0,int z0,double chance){
        var result=new ArrayList<Patch>();int cellX=Math.floorDiv(x0,CELL),cellZ=Math.floorDiv(z0,CELL);
        for(int x=cellX-1;x<=cellX+1;x++)for(int z=cellZ-1;z<=cellZ+1;z++){
            var patch=patch(seed,x,z,chance);
            if(patch!=null&&patch.intersects(x0,z0))result.add(patch);
        }
        return result;
    }
    public static Patch patch(long seed,int cellX,int cellZ,double chance){
        var random=new Random(GeologyPlan.hash(seed^0x4f4253494449414eL,cellX,0,cellZ));
        return random.nextDouble()>=chance?null:new Patch(cellX*CELL+8+random.nextInt(32),cellZ*CELL+8+random.nextInt(32),4+random.nextInt(4),4+random.nextInt(4));
    }
    public static boolean eligible(int y,double exposedRock,boolean mountain,int minimumY,double minimumRock){
        return mountain&&y>=minimumY&&exposedRock>=minimumRock;
    }
    public static int depth(Patch patch,int x,int z,int maximum){return Math.min(maximum,patch.distance(x,z)<.25?3:patch.distance(x,z)<.65?2:1);}
}
