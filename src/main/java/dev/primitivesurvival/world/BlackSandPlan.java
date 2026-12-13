package dev.primitivesurvival.world;

/** Broken, warped deposition ribbons follow terrain contours without circular anchors or chunk edges. */
public final class BlackSandPlan {
    private static long mix(long n){n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;n=(n^(n>>>27))*0x94d049bb133111ebL;return n^(n>>>31);}
    private static double value(long seed,int x,int z){return (mix(seed^x*0x632be59bd9b4e019L^z*0x9e3779b97f4a7c15L)>>>11)*0x1.0p-53;}
    private static double noise(long seed,int x,int z,int scale){
        double px=x/(double)scale,pz=z/(double)scale;int ix=(int)Math.floor(px),iz=(int)Math.floor(pz);double fx=px-ix,fz=pz-iz;fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);
        double a=value(seed,ix,iz)*(1-fx)+value(seed,ix+1,iz)*fx,b=value(seed,ix,iz+1)*(1-fx)+value(seed,ix+1,iz+1)*fx;return a*(1-fz)+b*fz;
    }
    public static boolean region(long seed,int x,int z,int rarity){return noise(seed^0x62616e6bL,x,z,32)>1-1.0/rarity;}
    public static boolean anyRegion(long seed,int x0,int z0,int rarity){return region(seed,x0,z0,rarity)||region(seed,x0+15,z0,rarity)||region(seed,x0,z0+15,rarity)||region(seed,x0+15,z0+15,rarity);}
    static boolean ribbon(long seed,int x,int z,int height,int seaLevel,int minimumWidth,int maximumWidth){
        double flow=(height-seaLevel)*.23+(noise(seed^0x77617270L,x,z,48)*2-1)*.8+(noise(seed^0x65646765L,x,z,9)*2-1)*.16;
        double width=.026*(minimumWidth+(maximumWidth-minimumWidth)*noise(seed^0x7769647468L,x,z,16));return Math.abs(flow-Math.rint(flow))<width;
    }
    public static boolean selected(long seed,int x,int z,int height,int seaLevel,int rarity,int minimumWidth,int maximumWidth){return region(seed,x,z,rarity)&&ribbon(seed,x,z,height,seaLevel,minimumWidth,maximumWidth);}
}
