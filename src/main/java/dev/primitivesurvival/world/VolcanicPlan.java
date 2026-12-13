package dev.primitivesurvival.world;

/** Seeded geological provinces plus a separate existing-terrain eligibility filter. No new biome/noise terrain. */
public final class VolcanicPlan {
    public enum Type { NONE,DORMANT,ACTIVE }
    public record Settings(double dormantChance,double activeChance,double dormantDensity,double activeDensity,int minimumHeight,double minimumRockFraction){
        public static final Settings DEFAULT=new Settings(.30,.06,.025,.12,110,.55);
        public Settings{if(!Double.isFinite(dormantChance+activeChance+dormantDensity+activeDensity+minimumRockFraction)||dormantChance<0||activeChance<0||dormantChance+activeChance>.8||dormantDensity<0||dormantDensity>1||activeDensity<0||activeDensity>1||minimumHeight<80||minimumHeight>250||minimumRockFraction<.25||minimumRockFraction>1)throw new IllegalArgumentException("Invalid volcanic settings");}
    }
    public record Zone(Type type,double weight,int centerX,int centerZ,int radius){}
    public static Zone zone(long seed,int x,int z,Settings settings){
        int rx=Math.floorDiv(x,768),rz=Math.floorDiv(z,768);Zone best=new Zone(Type.NONE,0,0,0,0);
        for(int cx=rx-1;cx<=rx+1;cx++)for(int cz=rz-1;cz<=rz+1;cz++){
            var random=new java.util.Random(GeologyPlan.hash(seed^0x564f4c43414e4fL,cx,0,cz));double roll=random.nextDouble();
            Type type=roll<settings.activeChance?Type.ACTIVE:roll<settings.activeChance+settings.dormantChance?Type.DORMANT:Type.NONE;if(type==Type.NONE)continue;
            int centerX=cx*768+256+random.nextInt(256),centerZ=cz*768+256+random.nextInt(256),radius=120+random.nextInt(100);
            double distance=Math.hypot((double)x-centerX,(double)z-centerZ)+24*(GeologyPlan.noise(seed^112,x,z,80)-.5);
            double weight=Math.max(0,Math.min(1,(radius-distance)/32));if(weight>best.weight)best=new Zone(type,weight,centerX,centerZ,radius);
        }
        return best;
    }
    public static Type eligible(Zone zone,int height,double rocks,Settings settings){return height>=settings.minimumHeight&&rocks>=settings.minimumRockFraction&&zone.weight>.15?zone.type:Type.NONE;}
    public static boolean decorate(long seed,int chunkX,int chunkZ,Type type,Settings settings){
        if(type==Type.NONE)return false;
        double roll=(GeologyPlan.hash(seed^113,chunkX,0,chunkZ)>>>11)*0x1.0p-53;
        return roll<(type==Type.ACTIVE?settings.activeDensity:settings.dormantDensity);
    }
    public static String ornament(long seed,int chunkX,int chunkZ,Type type){
        int roll=Math.floorMod(GeologyPlan.hash(seed^114,chunkX,0,chunkZ),100);
        if(type==Type.ACTIVE)return roll<38?"lava":roll<65?"geyser":"sulfur";
        return roll<2?"geyser":roll<55?"spring":"sulfur";
    }
}
