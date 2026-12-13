package dev.primitivesurvival.world.earth;

/** Equirectangular coordinates shared by map import, world generation and diagnostics. */
public record EarthProjection(int width, int height) {
    public static final EarthProjection EARTH = new EarthProjection(8_192, 4_096);
    /** Existing saves retain their original map resources and engine circumference. */
    public static final EarthProjection LEGACY = new EarthProjection(32_768, 16_384);
    public static final EarthProjection TEST = new EarthProjection(2_048, 1_024);

    public EarthProjection {
        if (width < 512 || width != height * 2 || width % 32 != 0) {
            throw new IllegalArgumentException("Earth dimensions must be 2:1, chunk aligned and at least 512 blocks wide");
        }
    }

    public Point toWorld(double longitude, double latitude) {
        requireFinite(longitude, latitude);
        if (Math.abs(latitude) > 90) throw new IllegalArgumentException("Latitude outside [-90,90]");
        return new Point(normalizeLongitude(longitude) / 360 * width, -latitude / 180 * height);
    }

    public Geographic toGeographic(double x, double z) {
        requireFinite(x, z);
        if (Math.abs(z) > height * .5) throw new IllegalArgumentException("Position outside polar limits");
        return new Geographic(normalizeLongitude(x / width * 360), -z / height * 180);
    }

    /** Canonical half-open east/west interval. North/south is deliberately not a torus. */
    public double foldX(double x) {
        requireFinite(x, 0);
        return x - width * Math.floor((x + width * .5) / width);
    }
    /** Reflect latitude across a pole and advance longitude by 180 degrees per crossing. */
    public PolarPoint foldPoles(double x,double z,float yaw){
        requireFinite(x,z);if(!Float.isFinite(yaw))throw new IllegalArgumentException("Invalid heading");
        double band=Math.floor((z+height*.5)/height),offset=z+height*.5-band*height;
        boolean reflected=Math.floorMod((long)band,2)==1;
        double latitude=reflected?height*.5-offset:-height*.5+offset;
        float heading=yaw;
        if(reflected){heading=(180-yaw)%360;if(heading>=180)heading-=360;if(heading<-180)heading+=360;}
        return new PolarPoint(foldX(x+(reflected?width*.5:0)),Math.clamp(latitude,-height*.5+.001,height*.5-.001),heading,reflected);
    }
    public record PolarPoint(double x,double z,float yaw,boolean reflected){}

    public double shortestDeltaX(double from, double to) { return foldX(to - from); }

    public boolean insidePoles(double z) { return Double.isFinite(z) && z >= -height * .5 && z < height * .5; }

    public static double normalizeLongitude(double longitude) {
        requireFinite(longitude, 0);
        return longitude - 360 * Math.floor((longitude + 180) / 360);
    }

    private static void requireFinite(double a, double b) {
        if (!Double.isFinite(a) || !Double.isFinite(b)) throw new IllegalArgumentException("Non-finite geographic coordinate");
    }

    public record Point(double x, double z) {}
    public record Geographic(double longitude, double latitude) {}
}
