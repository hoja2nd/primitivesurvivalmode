package dev.primitivesurvival.world;

import java.util.ArrayList;
import java.util.List;

/** Global-coordinate geology: evaluating adjacent chunks never depends on generation order. */
public final class GeologyPlan {
    public static long hash(long seed, int x, int y, int z) {
        long value = seed ^ x * 341873128712L ^ y * 132897987541L ^ z * 42317861L;
        value = (value ^ value >>> 30) * 0xbf58476d1ce4e5b9L;
        value = (value ^ value >>> 27) * 0x94d049bb133111ebL;
        return value ^ value >>> 31;
    }
    public static final int CHERT=0,SHALE=1,HORNFELS=2,OBSIDIAN=3,QUARTZITE=4,GRANITE=5,BASALT=6,LIMESTONE=7,SANDSTONE=8,STONE=9;
    private static double unit(long bits){return (bits>>>11)*0x1.0p-53;}
    private static double smooth(double t){return t*t*(3-2*t);}
    /** Interpolated global-coordinate fields; neither chunk size nor biome IDs are inputs. */
    public static double noise(long seed,double x,double z,int scale){
        double sx=x/scale,sz=z/scale;int ix=(int)Math.floor(sx),iz=(int)Math.floor(sz);
        double u=smooth(sx-ix),v=smooth(sz-iz);
        double a=unit(hash(seed,ix,0,iz)),b=unit(hash(seed,ix+1,0,iz)),c=unit(hash(seed,ix,0,iz+1)),d=unit(hash(seed,ix+1,0,iz+1));
        return (a+(b-a)*u)*(1-v)+(c+(d-c)*u)*v;
    }
    public static int rock(long seed,int x,int y,int z,int types){return Math.min(column(seed,x,z).at(y),types-1);}
    public static Column column(long seed,int x,int z){return column(seed,x,z,VolcanicPlan.Settings.DEFAULT);}
    public static Column column(long seed,int x,int z,VolcanicPlan.Settings settings){return new Column(seed,x,z,settings);}
    public static Column column(long seed,int x,int z,VolcanicPlan.Settings settings,int period,boolean volcanic){return new Column(seed,x,z,settings,period,volcanic);}
    /** Blend two existing seeded fields over one period; values and first derivatives join at the seam. */
    public static double periodicNoise(long seed,double x,double z,int scale,int period){
        if(period==0)return noise(seed,x,z,scale);
        double folded=x-period*Math.floor((x+period*.5)/period),t=smooth((folded+period*.5)/period);
        return noise(seed,folded,z,scale)*(1-t)+noise(seed,folded-period,z,scale)*t;
    }
    /** Expensive horizontal fields and intrusion candidates are computed once per column, not once per voxel. */
    public static final class Column {
        private final long seed;private final int x,z,period;private final double fold,environment,metamorphism;private final boolean volcanic,dyke;
        private final List<double[]> intrusions=new ArrayList<>(2);
        private Column(long seed,int x,int z,VolcanicPlan.Settings settings){
            this(seed,x,z,settings,0,false);
        }
        private Column(long seed,int sourceX,int z,VolcanicPlan.Settings settings,int period,boolean earthVolcanic){
            int x=period==0?sourceX:Math.floorMod(sourceX+period/2,period)-period/2;
            this.seed=seed;this.x=x;this.z=z;this.period=period;
            fold=24*(periodicNoise(seed^101,x,z,192,period)-.5)+8*(periodicNoise(seed^102,x,z,53,period)-.5);
            environment=periodicNoise(seed^103,x,z,640,period);metamorphism=periodicNoise(seed^105,x,z,512,period);
            volcanic=period==0?(noise(seed^106,x,z,640)>.73||VolcanicPlan.zone(seed,x,z,settings).type()!=VolcanicPlan.Type.NONE):earthVolcanic;
            dyke=Math.abs(periodicNoise(seed^107,x,z,96,period)-.5)<.018;
            int cellX=Math.floorDiv(x,512),cellZ=Math.floorDiv(z,512);
            for(int cx=cellX-1;cx<=cellX+1;cx++)for(int cz=cellZ-1;cz<=cellZ+1;cz++){
                int hashX=period==0?cx:Math.floorMod(cx+period/1024,period/512)-period/1024;
                long bits=hash(seed^108,hashX,0,cz);if(Math.floorMod(bits,4)==0)continue;
                var r=new java.util.Random(bits);double centerX=cx*512+96+r.nextInt(320),centerZ=cz*512+96+r.nextInt(320);
                double rx=90+r.nextInt(85),rz=90+r.nextInt(85),cy=-10+r.nextInt(90),ry=55+r.nextInt(50);
                double q=(x-centerX)*(x-centerX)/(rx*rx)+(z-centerZ)*(z-centerZ)/(rz*rz);
                if(q<1.32)intrusions.add(new double[]{q,cy,ry*ry});
            }
        }
        public int at(int y){
            double contact=Double.MAX_VALUE;for(var body:intrusions)contact=Math.min(contact,body[0]+(y-body[1])*(y-body[1])/body[2]);
            if(contact<1)return GRANITE;if(contact<1.28)return HORNFELS;
            int bed=Math.floorMod((int)Math.floor(y+fold),56);
            if(volcanic&&(dyke||bed<12)){
                if(bed==11&&y>0&&Math.floorMod(hash(seed^109,Math.floorDiv(x,5),Math.floorDiv(y,5),Math.floorDiv(z,5)),19)==0)return OBSIDIAN;
                return BASALT;
            }
            // Beds continue through every province; the old cover gate made entire caves ordinary stone.
            // Ordinary stone still occupies the majority of the stratigraphic cycle.
            if(bed<11||(bed>=16&&bed<26)||(bed>=32&&bed<38)||bed>=46)return STONE;
            int sediment=bed<16?(environment>.72?LIMESTONE:SANDSTONE):bed<32?SHALE:(environment<.3?SANDSTONE:LIMESTONE);
            if(sediment==SANDSTONE&&metamorphism>.65)return QUARTZITE;
            // Keep a limestone envelope around flint, including near intrusion contacts.
            if(sediment==LIMESTONE&&bed>=38&&contact>1.5){
                if(bed==39&&periodicNoise(seed^110,x,z,32,period)>.58)return CHERT;
                long bits=hash(seed^111,Math.floorDiv(x,8),Math.floorDiv(y,6),Math.floorDiv(z,8));
                if(bed>=40&&bed<=42&&Math.floorMod(bits,4)==0){int dx=Math.floorMod(x,8)-(2+(int)(bits>>>8&3)),dy=Math.floorMod(y,6)-(1+(int)(bits>>>12&3)),dz=Math.floorMod(z,8)-(2+(int)(bits>>>16&3));if(dx*dx+dy*dy+dz*dz<=5)return CHERT;}
            }
            return sediment;
        }
    }
    public static boolean oreHost(String id,int rock){
        if(id.equals("minecraft:iron_ore")||id.startsWith("minecraft:deepslate_")||id.equals("primitive_survival:copper_vein"))return false;
        if(id.equals("minecraft:redstone_ore"))return rock==STONE;
        if(id.equals("minecraft:copper_ore"))return rock==BASALT;
        if(id.equals("minecraft:coal_ore"))return rock==SHALE;
        if(id.equals("minecraft:gold_ore"))return rock==QUARTZITE;
        if(id.equals("minecraft:lapis_ore"))return rock==LIMESTONE;
        // Diamond-bearing kimberlite is an intrusive ore matrix, not a basalt bed.
        // Only its diamond-bearing blocks are represented; no ordinary kimberlite rock is registered.
        if(id.equals("minecraft:diamond_ore"))return rock!=OBSIDIAN;
        if(id.equals("minecraft:emerald_ore"))return rock==HORNFELS;
        if(id.equals("primitive_survival:cassiterite_ore")||id.equals("primitive_survival:quartz_vein"))return rock==GRANITE||rock==HORNFELS;
        if(id.equals("primitive_survival:galena_ore")||id.equals("primitive_survival:sphalerite_ore"))return rock==LIMESTONE;
        if(id.equals("primitive_survival:halite_ore"))return rock==SHALE||rock==LIMESTONE;
        if(id.equals("primitive_survival:cinnabar_ore"))return rock==BASALT||rock==HORNFELS;
        if(id.equals("primitive_survival:ruby_ore")||id.equals("primitive_survival:garnet_ore"))return rock==HORNFELS;
        if(id.equals("primitive_survival:sapphire_ore"))return rock==BASALT;
        if(id.equals("primitive_survival:opal_ore")||id.equals("primitive_survival:fine_sandstone"))return rock==SANDSTONE;
        if(id.equals("primitive_survival:hematite_ore"))return rock==SHALE||rock==LIMESTONE||rock==SANDSTONE||rock==HORNFELS||rock==BASALT;
        return rock!=OBSIDIAN;
    }
    public record Ore(String id, int minimum, int maximum, int attempts, int length, int radius, int rarity,
                      int provinceSize, double verticalRadius, int surfaceRarity, int surfaceRadius, int surfaceDepth) {
        public Ore(String id,int minimum,int maximum,int attempts,int length,int radius,int rarity){
            this(id,minimum,maximum,attempts,length,radius,rarity,128,bed(id)?1/Math.sqrt(2):radius,0,1,1);
        }
    }
    private static boolean bed(String id){return id.equals("primitive_survival:halite_ore")||id.equals("primitive_survival:fine_sandstone");}
    public record Vein(String id, double ax, double ay, double az, double bx, double by, double bz, int radius, double verticalRadius) {
        public Vein(String id,double ax,double ay,double az,double bx,double by,double bz,int radius){
            this(id,ax,ay,az,bx,by,bz,radius,bed(id)?1/Math.sqrt(2):radius);
        }
        public boolean contains(int x, int y, int z) {
            double dx = bx - ax, dy = by - ay, dz = bz - az;
            double t = Math.max(0, Math.min(1, ((x - ax)*dx + (y - ay)*dy + (z - az)*dz) / (dx*dx + dy*dy + dz*dz)));
            double rx = x - ax - t*dx, ry = y - ay - t*dy, rz = z - az - t*dz;
            return rx*rx + ry*ry*radius*radius/(verticalRadius*verticalRadius) + rz*rz <= radius*radius;
        }
        public boolean intersects(int minX, int minZ) {
            return Math.max(ax,bx) + radius >= minX && Math.min(ax,bx) - radius <= minX + 15 &&
                Math.max(az,bz) + radius >= minZ && Math.min(az,bz) - radius <= minZ + 15;
        }
    }
    public static List<Vein> veins(long seed, int chunkX, int chunkZ, List<Ore> ores) {
        return veins(seed,chunkX,chunkZ,ores,0);
    }
    public static List<Vein> veins(long seed, int chunkX, int chunkZ, List<Ore> ores,int period) {
        var veins = new ArrayList<Vein>();
        for(var ore:ores){
            int rx=Math.floorDiv(chunkX,ore.provinceSize),rz=Math.floorDiv(chunkZ,ore.provinceSize);
            for(int cx=rx-1;cx<=rx+1;cx++)for(int cz=rz-1;cz<=rz+1;cz++)
                for(var vein:provinceDeposits(seed,cx,cz,ore,period))if(vein.intersects(chunkX,chunkZ))veins.add(vein);
        }
        return List.copyOf(veins);
    }
    /** All candidates in one 128-block province, also used to locate/test rare deposits without generating terrain. */
    public static List<Vein> regionDeposits(long seed,int cx,int cz,List<Ore> ores,int period){
        var veins=new ArrayList<Vein>();
        for(var ore:ores){
            int span=ore.provinceSize/128;
            for(var vein:provinceDeposits(seed,Math.floorDiv(cx,span),Math.floorDiv(cz,span),ore,period))
                if(Math.floorDiv((int)Math.round((vein.ax+vein.bx)/2),128)==cx&&Math.floorDiv((int)Math.round((vein.az+vein.bz)/2),128)==cz)veins.add(vein);
        }
        return List.copyOf(veins);
    }
    private static List<Vein> provinceDeposits(long seed,int cx,int cz,Ore ore,int period){
        var veins=new ArrayList<Vein>();
        for(int n = 0; n < ore.attempts; n++) {
                int hashX=period==0?cx:Math.floorMod(cx+period/(2*ore.provinceSize),period/ore.provinceSize)-period/(2*ore.provinceSize);
                long bits = hash(seed ^ ore.id.hashCode(), hashX, n, cz);
                if(Math.floorMod(bits, ore.rarity) != 0) continue;
                var random = new java.util.Random(bits);
                double x = cx*ore.provinceSize + random.nextInt(ore.provinceSize), z = cz*ore.provinceSize + random.nextInt(ore.provinceSize);
                double y = ore.minimum + random.nextInt(ore.maximum - ore.minimum + 1);
                double angle = random.nextDouble()*Math.PI*2;
                double dx = Math.cos(angle)*ore.length/2, dz = Math.sin(angle)*ore.length/2, dy = random.nextDouble()*12 - 6;
                if(bed(ore.id))dy=0;
                var vein = new Vein(ore.id, x - dx, y - dy, z - dz, x + dx, y + dy, z + dz, ore.radius,ore.verticalRadius);
                veins.add(vein);
            }
        return List.copyOf(veins);
    }
    /** A small erosion exposure. Absolute coordinates make patches agree across chunk boundaries. */
    public record Outcrop(String id,int x,int z,int radius,int depth,long shapeSeed,long footprint){
        public Outcrop(String id,int x,int z,int radius,int depth){this(id,x,z,radius,depth,hash(id.hashCode(),x,0,z));}
        public Outcrop(String id,int x,int z,int radius,int depth,long seed){this(id,x,z,radius,depth,seed,roughMetal(id)?footprint(seed,radius):0);}
        private static boolean roughMetal(String id){return id.equals("minecraft:copper_ore")||id.equals("primitive_survival:hematite_ore");}
        private static double score(long seed,int dx,int dz,int radius){if(dx==0&&dz==0)return -radius*radius;double a=unit(seed)*Math.PI*2,u=dx*Math.cos(a)+dz*Math.sin(a),v=-dx*Math.sin(a)+dz*Math.cos(a);v+=u*(unit(hash(seed,1,7,3))-.5)*.65;return u*u/1.65+v*v/0.8+(unit(hash(seed,dx,9,dz))-.5)*radius*radius*1.2;}
        private static long footprint(long seed,int radius){var cells=new ArrayList<Integer>();int width=radius*2+1,count=0;for(int z=-radius;z<=radius;z++)for(int x=-radius;x<=radius;x++){cells.add((z+radius)*width+x+radius);if(x*x+z*z<=radius*radius)count++;}cells.sort(java.util.Comparator.<Integer>comparingDouble(i->score(seed,i%width-radius,i/width-radius,radius)).thenComparingInt(i->i));long mask=0;for(int i=0;i<count;i++)mask|=1L<<cells.get(i);return mask;}
        public boolean contains(int px,int pz){int dx=px-x,dz=pz-z;if(!roughMetal(id))return dx*dx+dz*dz<=radius*radius;if(Math.abs(dx)>radius||Math.abs(dz)>radius)return false;return (footprint&(1L<<((dz+radius)*(2*radius+1)+dx+radius)))!=0;}
        public int depthAt(int px,int pz){
            if(!roughMetal(id))return Math.max(1,depth-((px-x)*(px-x)+(pz-z)*(pz-z))/Math.max(1,radius));
            if(!contains(px,pz))return 0;int width=radius*2+1,index=(pz-z+radius)*width+px-x+radius,rank=0;double own=score(shapeSeed,px-x,pz-z,radius);var levels=new ArrayList<Integer>();
            for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++){if(dx*dx+dz*dz<=radius*radius)levels.add(Math.max(1,depth-(dx*dx+dz*dz)/Math.max(1,radius)));int i=(dz+radius)*width+dx+radius;if((footprint&(1L<<i))!=0){double s=score(shapeSeed,dx,dz,radius);if(s<own||s==own&&i<index)rank++;}}
            levels.sort(java.util.Comparator.reverseOrder());return levels.get(rank);
        }
        public boolean intersects(int minX,int minZ){return x+radius>=minX&&x-radius<=minX+15&&z+radius>=minZ&&z-radius<=minZ+15;}
    }
    public static List<Outcrop> outcrops(long seed,int chunkX,int chunkZ,List<Ore> ores,int period){
        var result=new ArrayList<Outcrop>();
        List<Vein> salt=null;
        for(var ore:ores){
            if(ore.surfaceRarity==0)continue;
            boolean regional=ore.provinceSize>128;
            if(regional&&salt==null)salt=veins(seed,chunkX,chunkZ,ores.stream().filter(o->o.provinceSize>128).toList(),period);
            for(int cx=Math.floorDiv(chunkX-ore.surfaceRadius,32);cx<=Math.floorDiv(chunkX+15+ore.surfaceRadius,32);cx++)
                for(int cz=Math.floorDiv(chunkZ-ore.surfaceRadius,32);cz<=Math.floorDiv(chunkZ+15+ore.surfaceRadius,32);cz++){
                    int hashX=period==0?cx:Math.floorMod(cx+period/64,period/32)-period/64;
                    long bits=hash(seed^ore.id.hashCode()^0x63b4a902L,hashX,0,cz);
                    if(Math.floorMod(bits,ore.surfaceRarity)!=0)continue;
                    var random=new java.util.Random(bits);
                    var candidate=new Outcrop(ore.id,cx*32+4+random.nextInt(24),cz*32+4+random.nextInt(24),ore.surfaceRadius,ore.surfaceDepth,bits);
                    if(!candidate.intersects(chunkX,chunkZ))continue;
                    if(regional&&salt.stream().noneMatch(v->v.id.equals(ore.id)&&v.contains(candidate.x,(int)Math.round(v.ay),candidate.z)))continue;
                    result.add(candidate);
                }
        }
        return List.copyOf(result);
    }
}
